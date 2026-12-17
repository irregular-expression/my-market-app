package ru.irrexp.practicum.payment_service.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.payment_service.service.BalanceService;
import ru.irrexp.practicum.payment_service.api.BalanceApi;
import ru.irrexp.practicum.payment_service.server.domain.PaymentRequest;
import ru.irrexp.practicum.payment_service.server.domain.PaymentResponse;

@RestController
@RequiredArgsConstructor
public class BalanceController implements BalanceApi {

    private final BalanceService balanceService;

    @Override
    public Mono<ResponseEntity<Long>> getBalance(Long accountId, ServerWebExchange exchange) {
        return balanceService.getBalance(accountId).map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<PaymentResponse>> makePayment(Long accountId, Mono<PaymentRequest> paymentRequest,
                                                             ServerWebExchange exchange) {
        return paymentRequest
                .flatMap(r -> balanceService.withdraw(accountId, r.getAttemptId(), r.getSum()))
                .map(result -> ResponseEntity.ok(new PaymentResponse()
                                                          .status(result.getStatus())
                                                          .message(result.getMessage())));

    }

}
