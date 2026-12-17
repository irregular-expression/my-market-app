package ru.irrexp.practicum.mymarket.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.mymarket.dto.AttemptDraft;
import ru.irrexp.practicum.mymarket.dto.CartDraft;
import ru.irrexp.practicum.mymarket.dto.OrderDetailResponse;
import ru.irrexp.practicum.mymarket.dto.OrderDraft;
import ru.irrexp.practicum.mymarket.dto.OrderDto;
import ru.irrexp.practicum.mymarket.entity.AttemptItem;
import ru.irrexp.practicum.mymarket.entity.CartItem;
import ru.irrexp.practicum.mymarket.entity.Item;
import ru.irrexp.practicum.mymarket.entity.Order;
import ru.irrexp.practicum.mymarket.entity.OrderItem;
import ru.irrexp.practicum.mymarket.entity.PurchaseAttempt;
import ru.irrexp.practicum.mymarket.enums.PaymentStatus;
import ru.irrexp.practicum.mymarket.exception.ItemNotFoundException;
import ru.irrexp.practicum.mymarket.exception.OrderNotFoundException;
import ru.irrexp.practicum.mymarket.exception.UnavailableBuyOperationException;
import ru.irrexp.practicum.mymarket.mapper.OrderItemMapper;
import ru.irrexp.practicum.mymarket.mapper.OrderMapper;
import ru.irrexp.practicum.mymarket.repository.AttemptRepository;
import ru.irrexp.practicum.mymarket.repository.CartItemRepository;
import ru.irrexp.practicum.mymarket.repository.ItemRepository;
import ru.irrexp.practicum.mymarket.repository.OrderItemRepository;
import ru.irrexp.practicum.mymarket.repository.OrderRepository;
import ru.irrexp.practicum.mymarket.service.BalanceService;
import ru.irrexp.practicum.mymarket.service.OrderService;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderItemRepository orderItemRepository;
    private final ItemRepository itemRepository;
    private final OrderItemMapper orderItemMapper;
    private final OrderMapper orderMapper;
    private final BalanceService balanceService;
    private final AttemptRepository attemptRepository;

    @Override
    @Transactional(readOnly = true)
    public Flux<OrderDto> getOrders() {
        return orderRepository.findAll()
                .collectList()
                .flatMapMany(this::buildOrderDtos);
    }

    private Flux<OrderDto> buildOrderDtos(List<Order> orders) {
        if (orders.isEmpty()) {
            return Flux.empty();
        }
        return orderItemRepository.findAll()
                .collectList()
                .flatMapMany(orderItems -> buildOrderDtoWithItems(orders, groupByOrderId(orderItems)));
    }

    private Map<Long, List<OrderItem>> groupByOrderId(List<OrderItem> orderItems) {
        return orderItems.stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
    }

    private Flux<OrderDto> buildOrderDtoWithItems(List<Order> orders, Map<Long, List<OrderItem>> itemsByOrderId) {
        List<Long> itemIds = itemsByOrderId.values().stream()
                .flatMap(List::stream)
                .map(OrderItem::getItemId)
                .toList();

        return itemRepository.findAllById(itemIds)
                .collectMap(Item::getId, Function.identity())
                .flatMapMany(itemMap -> Flux.fromIterable(orders)
                        .map(order -> orderMapper.toDtoWithItems(order, itemsByOrderId.getOrDefault(order.getId(), List.of()), itemMap)));
    }

    @Override
    @Transactional(readOnly = true)
    public Mono<OrderDetailResponse> getOrder(long id, boolean newOrder) {
        return orderRepository.findById(id)
                .switchIfEmpty(Mono.error(new OrderNotFoundException("Заказ не найден")))
                .flatMap(order -> orderItemRepository.findByOrderId(order.getId())
                        .collectList()
                        .flatMap(this::requireOrderItems)
                        .flatMap(orderItems -> loadItemMap(orderItems)
                                .map(itemMap -> new OrderDetailResponse(orderMapper.toDtoWithItems(order, orderItems, itemMap), newOrder))));
    }

    private Mono<List<OrderItem>> requireOrderItems(List<OrderItem> orderItems) {
        return orderItems == null || orderItems.isEmpty()
                ? Mono.error(new OrderNotFoundException("В заказе отсутствуют позиции"))
                : Mono.just(orderItems);
    }

    private Mono<Map<Long, Item>> loadItemMap(List<OrderItem> orderItems) {
        List<Long> itemIds = orderItems.stream()
                .map(OrderItem::getItemId)
                .distinct()
                .toList();

        return itemRepository.findAllById(itemIds)
                .collectMap(Item::getId, Function.identity())
                .flatMap(itemMap -> requireItems(itemIds, itemMap));
    }

    private Mono<Map<Long, Item>> requireItems(List<Long> itemIds, Map<Long, Item> itemMap) {
        return itemIds.stream().allMatch(itemMap::containsKey)
                ? Mono.just(itemMap)
                : Mono.error(new ItemNotFoundException("Заказанный товар отсутствует в каталоге"));
    }

    @Override
    public Mono<Long> buy() {
        return loadCartItems()
                .flatMap(this::loadItemsForCart)
                .flatMap(this::buildOrderDraft)
                .flatMap(balanceService::saveAttempt)           // T1: попытка + снапшот, статус PENDING
                .flatMap(balanceService::payAttempt)            // HTTP-вызов, вне всяких транзакций
                .flatMap(this::createOrder);     // T2: заказ + очистка корзины + статус PAID
    }

    private Mono<Void> markAttemptPayed(AttemptDraft draft) {
        return attemptRepository.updateStatus(draft.attemptId(), PaymentStatus.SUCCESS)
                .then(Mono.empty());
    }

    private Mono<Void> markAttemptFailed(AttemptDraft draft, Throwable error) {
        return attemptRepository.updateStatus(draft.attemptId(), PaymentStatus.ERROR)
                .then(Mono.error(error));
    }


    private Mono<CartDraft> loadCartItems() {
        return cartItemRepository.findAll()
                .collectList()
                .flatMap(this::requireNonEmptyCart);
    }

    private Mono<CartDraft> requireNonEmptyCart(List<CartItem> cartItems) {
        return cartItems.isEmpty()
                ? Mono.error(new UnavailableBuyOperationException("Корзина пуста"))
                : Mono.just(new CartDraft(cartItems));
    }

    private Mono<CartDraft> loadItemsForCart(CartDraft draft) {
        List<Long> itemIds = draft.cartItems().stream()
                .map(CartItem::getItemId)
                .toList();

        return itemRepository.findAllById(itemIds)
                .collectMap(Item::getId, Function.identity())
                .map(draft::withItemMap);
    }

    private Mono<OrderDraft> buildOrderDraft(CartDraft draft) {
        List<OrderItem> orderItems = draft.cartItems().stream()
                .map(cartItem -> orderItemMapper.toOrderItem(cartItem, draft.itemMap().get(cartItem.getItemId())))
                .toList();

        long totalSum = orderItems.stream()
                .mapToLong(orderItem -> orderItem.getPrice() * orderItem.getCount())
                .sum();

        return Mono.just(new OrderDraft(orderItems, draft.cartItems(), totalSum));
    }

    private Mono<Long> createOrder(AttemptDraft draft) {
        Order order = new Order();
        order.setTotalSum(draft.totalSum());

        return orderRepository.save(order)
                .flatMap(savedOrder -> {
                    draft.order().orderItems().forEach(orderItem -> orderItem.setOrderId(savedOrder.getId()));
                    return saveOrderItems(draft.order().orderItems())
                            .then(clearCart(draft.order()))
                            .then(markAttemptPayed(draft))
                            .thenReturn(savedOrder.getId());
                });
    }

    private Mono<Void> saveOrderItems(List<OrderItem> orderItems) {
        return Flux.fromIterable(orderItems)
                .flatMap(orderItemRepository::save)
                .then();
    }

    private Mono<Void> clearCart(OrderDraft draft) {
        return cartItemRepository.deleteAll(draft.cartItems()).then();
    }

}


