package ru.irrexp.practicum.payment_service.service;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.payment_service.server.domain.PaymentResponse;

import java.util.UUID;

public interface BalanceService {

    Mono<Long> getBalance(Long accountId);

    Mono<PaymentResponse> withdraw(Long accountId, UUID attemptId, Long sum);

}
