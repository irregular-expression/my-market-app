package ru.irrexp.practicum.mymarket.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import ru.irrexp.practicum.mymarket.dto.ItemDto;
import ru.irrexp.practicum.mymarket.entity.CartItem;
import ru.irrexp.practicum.mymarket.entity.Item;
import ru.irrexp.practicum.mymarket.enums.ActionType;
import ru.irrexp.practicum.mymarket.repository.CartItemRepository;
import ru.irrexp.practicum.mymarket.repository.ItemRepository;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CartServiceTest {

    @Autowired
    private CartService cartService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @BeforeEach
    void cleanUp() {
        cartItemRepository.deleteAll().then(itemRepository.deleteAll()).block();
    }

    private Item item(String title, long price) {
        Item item = new Item();
        item.setTitle(title);
        item.setDescription("Описание " + title);
        item.setImgPath("/img/" + title + ".png");
        item.setPrice(price);
        return item;
    }

    private CartItem cartItem(long itemId, int count) {
        CartItem cartItem = new CartItem();
        cartItem.setItemId(itemId);
        cartItem.setCount(count);
        return cartItem;
    }

    @Test
    @DisplayName("getCart — пустая корзина: пустой список и нулевая сумма")
    void getCart_empty() {
        StepVerifier.create(cartService.getCart())
                .assertNext(response -> {
                    assertThat(response.items()).isEmpty();
                    assertThat(response.total()).isZero();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("getCart — два товара: DTO содержат счётчики корзины, сумма корректна")
    void getCart_withItems() {
        Item milk = itemRepository.save(item("Молоко", 89L)).block();
        Item bread = itemRepository.save(item("Хлеб", 45L)).block();
        cartItemRepository.save(cartItem(milk.getId(), 2)).block();
        cartItemRepository.save(cartItem(bread.getId(), 1)).block();

        StepVerifier.create(cartService.getCart())
                .assertNext(response -> {
                    assertThat(response.items()).hasSize(2);
                    assertThat(response.total()).isEqualTo(223L);

                    ItemDto milkDto = response.items().stream()
                            .filter(dto -> dto.id() == milk.getId())
                            .findFirst()
                            .orElseThrow();
                    assertThat(milkDto.title()).isEqualTo("Молоко");
                    assertThat(milkDto.price()).isEqualTo(89L);
                    assertThat(milkDto.count()).isEqualTo(2);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("updateCartItem PLUS — счётчик увеличивается, ответ отражает новую корзину")
    void updateCartItem_plus_increasesCount() {
        Item milk = itemRepository.save(item("Молоко", 89L)).block();
        cartItemRepository.save(cartItem(milk.getId(), 1)).block();

        StepVerifier.create(cartService.updateCartItem(milk.getId(), ActionType.PLUS))
                .verifyComplete();

        assertThat(cartItemRepository.findByItemId(milk.getId()).block().getCount()).isEqualTo(2);
    }

    @RepeatedTest(value = 20, name = "гонка PLUS, итерация {currentRepetition}")
    void updateCartItem_concurrentPlus_lostUpdate() {
        Item milk = itemRepository.save(item("Молоко", 89L)).block();
        cartItemRepository.save(cartItem(milk.getId(), 1)).block();

        Mono.when(
                Mono.defer(() -> cartService.updateCartItem(milk.getId(), ActionType.PLUS)),
                Mono.defer(() -> cartService.updateCartItem(milk.getId(), ActionType.PLUS))
        ).block();

        // корректный результат — 3; при гонке будет 2
        assertThat(cartItemRepository.findByItemId(milk.getId()).block().getCount())
                .isEqualTo(3);
    }

    @Test
    @DisplayName("updateCartItem MINUS до нуля — позиция удаляется, корзина пустеет")
    void updateCartItem_minusToZero_removesPosition() {
        Item milk = itemRepository.save(item("Молоко", 89L)).block();
        cartItemRepository.save(cartItem(milk.getId(), 1)).block();

        StepVerifier.create(cartService.updateCartItem(milk.getId(), ActionType.MINUS))
                .verifyComplete();

        assertThat(cartItemRepository.findByItemId(milk.getId()).block()).isNull();
    }

    @Test
    @DisplayName("updateCartItem DELETE — позиция удаляется независимо от счётчика")
    void updateCartItem_delete_removesPosition() {
        Item milk = itemRepository.save(item("Молоко", 89L)).block();
        cartItemRepository.save(cartItem(milk.getId(), 5)).block();

        StepVerifier.create(cartService.updateCartItem(milk.getId(), ActionType.DELETE))
                .verifyComplete();

        assertThat(cartItemRepository.findByItemId(milk.getId()).block()).isNull();
    }

}

