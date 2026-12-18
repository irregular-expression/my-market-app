package ru.irrexp.practicum.mymarket.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.mymarket.dto.CartResponse;
import ru.irrexp.practicum.mymarket.entity.CartItem;
import ru.irrexp.practicum.mymarket.entity.Item;
import ru.irrexp.practicum.mymarket.enums.ActionType;
import ru.irrexp.practicum.mymarket.exception.ItemNotFoundException;
import ru.irrexp.practicum.mymarket.mapper.CartMapper;
import ru.irrexp.practicum.mymarket.repository.CartItemRepository;
import ru.irrexp.practicum.mymarket.repository.ItemRepository;
import ru.irrexp.practicum.mymarket.service.CartService;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartServiceImpl implements CartService {

    private static final String ITEM_CACHE_KEY_PREFIX = "item:";

    @Value("${mymarket.cache.item-ttl}")
    private Integer itemCacheTtl;

    private final CartItemRepository cartItemRepository;
    private final ItemRepository itemRepository;
    private final CartMapper cartMapper;
    private final ReactiveRedisTemplate<String, Item> itemRedisTemplate;

    @Override
    @Transactional(readOnly = true)
    public Mono<CartResponse> getCart() {
        return cartItemRepository.findAll()
                .collectList()
                .flatMap(this::buildCartResponse);
    }

    @Override
    @Transactional
    public Mono<Void> updateCartItem(long itemId, ActionType action) {
        return applyAction(itemId, action);
    }

    @Override
    @Transactional
    public Mono<Void> processCartItemAction(CartItem cartItem, ActionType action) {
        return applyAction(cartItem.getItemId(), action);
    }

    private Mono<Void> applyAction(long itemId, ActionType action) {
        return switch (action) {
            case PLUS -> increment(itemId);
            case MINUS, DELETE -> decrementOrRemove(itemId, action);
        };
    }

    private Mono<Void> increment(long itemId) {
        return itemRepository.existsById(itemId)
                .filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.error(new ItemNotFoundException("Товар не найден")))
                .then(cartItemRepository.upsertIncrement(itemId));
    }

    private Mono<Void> decrementOrRemove(long itemId, ActionType action) {
        return cartItemRepository.findByItemIdForUpdate(itemId)
                .flatMap(locked -> {
                    int newCount = switch (action) {
                        case MINUS -> Math.max(0, locked.getCount() - 1);
                        case DELETE -> 0;
                        default -> locked.getCount();
                    };
                    locked.setCount(newCount);
                    return newCount == 0
                            ? cartItemRepository.delete(locked).then()
                            : cartItemRepository.save(locked).then();
                });
    }

    private Mono<CartResponse> buildCartResponse(List<CartItem> cartItems) {
        if (cartItems.isEmpty()) {
            return Mono.just(new CartResponse(List.of(), 0L));
        }
        List<Long> itemIds = cartItems.stream()
                .map(CartItem::getItemId)
                .toList();
        return loadCatalogItems(itemIds)
                .map(itemMap -> cartMapper.toCartResponse(cartItems, itemMap));
    }

    private Mono<Map<Long, Item>> loadCatalogItems(List<Long> itemIds) {
        List<Long> distinctIds = itemIds.stream().distinct().toList();
        List<String> keys = distinctIds.stream()
                .map(id -> ITEM_CACHE_KEY_PREFIX + id)
                .toList();

        return itemRedisTemplate.opsForValue().multiGet(keys)
                .onErrorResume(e -> {
                    log.warn("Ошибка чтения кеша товаров из корзины: {}", e.getMessage());
                    return Mono.just(Collections.nCopies(distinctIds.size(), null));
                })
                .flatMap(cached -> {
                    Map<Long, Item> hits = new HashMap<>();
                    List<Long> missingIds = new ArrayList<>();

                    for (int i = 0; i < distinctIds.size(); i++) {
                        Item cachedItem = cached.get(i);
                        if (cachedItem != null) {
                            hits.put(distinctIds.get(i), cachedItem);
                        } else {
                            missingIds.add(distinctIds.get(i));
                        }
                    }
                    return loadMissingItems(missingIds)
                            .map(missingMap -> {
                                hits.putAll(missingMap);
                                return hits;
                            });
                });
    }

    private Mono<Map<Long, Item>> loadMissingItems(List<Long> missingIds) {
        if (missingIds.isEmpty()) {
            return Mono.just(Map.of());
        }
        return itemRepository.findAllById(missingIds)
                .collectMap(Item::getId, Function.identity())
                .flatMap(items -> Flux.fromIterable(items.values())
                        .flatMap(this::cacheItem)
                        .then(Mono.just(items)));
    }

    private Mono<Boolean> cacheItem(Item item) {
        return itemRedisTemplate.opsForValue()
                .set(ITEM_CACHE_KEY_PREFIX + item.getId(), item, Duration.ofMinutes(itemCacheTtl))
                .onErrorResume(e -> {
                    log.warn("Не удалось записать товар {} в кеш: {}", item.getId(), e.getMessage());
                    return Mono.empty();
                });
    }

}