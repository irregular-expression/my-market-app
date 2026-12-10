package ru.irrexp.practicum.mymarket.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.market_app.api.BalanceApi;
import ru.irrexp.practicum.market_app.client.domain.PaymentRequest;
import ru.irrexp.practicum.market_app.client.domain.PaymentResponse;
import ru.irrexp.practicum.mymarket.dto.OrderDraft;
import ru.irrexp.practicum.mymarket.exception.UnavailableBuyOperationException;
import ru.irrexp.practicum.mymarket.service.BalanceService;

@Service
@RequiredArgsConstructor
@Slf4j
public class BalanceServiceImpl implements BalanceService {

    private final BalanceApi balanceApi;

    private static final Long TEST_USER_ACCOUNT = 1L;

    @Override
    public Mono<OrderDraft> payForOrder(OrderDraft draft) {
        PaymentRequest paymentRequest = new PaymentRequest().sum(draft.totalSum());

        return balanceApi.makePayment(TEST_USER_ACCOUNT, paymentRequest)
                .flatMap(this::requireSuccessfulPayment)
                .thenReturn(draft);
    }

    @Override
    public Mono<Long> getBalance() {
        return balanceApi.getBalance(TEST_USER_ACCOUNT);
    }

    private Mono<PaymentResponse> requireSuccessfulPayment(PaymentResponse response) {
        return response.getStatus() == PaymentResponse.StatusEnum.SUCCESS
                ? Mono.just(response)
                : Mono.error(new UnavailableBuyOperationException(response.getMessage()));
    }



}
