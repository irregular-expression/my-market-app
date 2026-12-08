package ru.irrexp.practicum.mymarket.service;

import reactor.core.publisher.Mono;
import ru.irrexp.practicum.mymarket.dto.OrderDraft;

public interface BalanceService {

    Mono<OrderDraft> payForOrder(OrderDraft draft);

    Mono<Long> getBalance();

}
