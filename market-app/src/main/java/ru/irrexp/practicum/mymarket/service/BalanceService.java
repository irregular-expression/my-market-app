package ru.irrexp.practicum.mymarket.service;

import reactor.core.publisher.Mono;
import ru.irrexp.practicum.mymarket.dto.AttemptDraft;
import ru.irrexp.practicum.mymarket.dto.OrderDraft;

public interface BalanceService {

    Mono<AttemptDraft> saveAttempt(OrderDraft draft);

    Mono<AttemptDraft> payAttempt(AttemptDraft draft);

    Mono<Long> getBalance();

}
