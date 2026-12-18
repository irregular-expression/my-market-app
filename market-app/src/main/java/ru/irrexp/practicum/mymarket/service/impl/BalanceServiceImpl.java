package ru.irrexp.practicum.mymarket.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.market_app.api.BalanceApi;
import ru.irrexp.practicum.market_app.client.domain.PaymentRequest;
import ru.irrexp.practicum.market_app.client.domain.PaymentResponse;
import ru.irrexp.practicum.mymarket.dto.AttemptDraft;
import ru.irrexp.practicum.mymarket.dto.OrderDraft;
import ru.irrexp.practicum.mymarket.entity.AttemptItem;
import ru.irrexp.practicum.mymarket.entity.PurchaseAttempt;
import ru.irrexp.practicum.mymarket.enums.PaymentStatus;
import ru.irrexp.practicum.mymarket.exception.UnavailableBuyOperationException;
import ru.irrexp.practicum.mymarket.repository.AttemptItemRepository;
import ru.irrexp.practicum.mymarket.repository.AttemptRepository;
import ru.irrexp.practicum.mymarket.service.BalanceService;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BalanceServiceImpl implements BalanceService {

    private final BalanceApi balanceApi;
    private final AttemptRepository attemptRepository;
    private final AttemptItemRepository attemptItemRepository;

    private static final Long TEST_USER_ACCOUNT = 1L;

    @Override
    public Mono<Long> getBalance() {
        return balanceApi.getBalance(TEST_USER_ACCOUNT);
    }

    private Mono<PaymentResponse> requireSuccessfulPayment(PaymentResponse response) {
        return switch (response.getStatus()) {
            case SUCCESS -> Mono.just(response);
            case ERROR -> Mono.error(new UnavailableBuyOperationException(response.getMessage()));
        };
    }

    private Throwable translatePaymentFailure(Throwable error) {
        if (error instanceof UnavailableBuyOperationException) {
            return error;
        }
        return new UnavailableBuyOperationException("Сервис оплаты недоступен");
    }

    public Mono<AttemptDraft> saveAttempt(OrderDraft draft) {
        return attemptRepository.save(new PurchaseAttempt(TEST_USER_ACCOUNT, draft.totalSum()))
                .flatMap(saved -> {
                    List<AttemptItem> snapshot = draft.orderItems().stream()
                            .map(oi -> new AttemptItem(saved.getId(), oi.getItemId(), oi.getPrice(), oi.getCount()))
                            .toList();;
                    return attemptItemRepository.saveAll(snapshot)
                            .then(Mono.just(new AttemptDraft(saved.getId(),
                                                             saved.getAccountId(),
                                                             saved.getTotalSum(),
                                                             saved.getStatus(),
                                                             draft,
                                                             snapshot)));
                });
    }

    public Mono<AttemptDraft> payAttempt(AttemptDraft draft) {
        PaymentRequest paymentRequest = new PaymentRequest()
                .sum(draft.order().totalSum())
                .attemptId(draft.attemptId());

        return balanceApi.makePayment(TEST_USER_ACCOUNT, paymentRequest)
                .switchIfEmpty(Mono.error(new UnavailableBuyOperationException("Сервис оплаты не вернул результат")))
                .flatMap(this::requireSuccessfulPayment)
                .map(response -> draft);
    }



}
