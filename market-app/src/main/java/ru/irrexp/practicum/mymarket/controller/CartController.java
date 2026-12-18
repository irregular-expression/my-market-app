package ru.irrexp.practicum.mymarket.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.reactive.result.view.Rendering;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.mymarket.controller.api.CartApi;
import ru.irrexp.practicum.mymarket.dto.UpdateCartRequest;
import ru.irrexp.practicum.mymarket.service.BalanceService;
import ru.irrexp.practicum.mymarket.service.CartService;

import java.util.Optional;

@Controller
@RequiredArgsConstructor
@Slf4j
public class CartController implements CartApi {

    private final CartService cartService;
    private final BalanceService balanceService;

    @Override
    public Mono<Rendering> getCartItems() {
        return cartService.getCart()
                .flatMap(cart -> balanceService.getBalance()
                        .map(Optional::of)
                        .onErrorResume(e -> {
                            log.error("Не удалось получить баланс: {}", e.getMessage());
                            return Mono.just(Optional.empty());
                        })
                        .map(balance -> Rendering.view("cart")
                                .modelAttribute("items", cart.items())
                                .modelAttribute("total", cart.total())
                                .modelAttribute("balance", balance.orElse(null))
                                .build()));
    }


    @Override
    public Mono<Rendering> updateCartItem(UpdateCartRequest updateCartRequest) {
        return cartService.updateCartItem(updateCartRequest.id(), updateCartRequest.action())
                .then(Mono.just(Rendering.redirectTo("/cart/items").build()));
    }
}


