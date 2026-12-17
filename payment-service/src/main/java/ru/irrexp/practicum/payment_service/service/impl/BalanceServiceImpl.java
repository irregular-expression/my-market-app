package ru.irrexp.practicum.payment_service.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.payment_service.entity.Account;
import ru.irrexp.practicum.payment_service.entity.Payment;
import ru.irrexp.practicum.payment_service.enums.PaymentStatus;
import ru.irrexp.practicum.payment_service.repository.AccountRepository;
import ru.irrexp.practicum.payment_service.repository.PaymentRepository;
import ru.irrexp.practicum.payment_service.server.domain.PaymentResponse;
import ru.irrexp.practicum.payment_service.service.BalanceService;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BalanceServiceImpl implements BalanceService {

    private final AccountRepository accountRepository;
    private final PaymentRepository paymentRepository;

    @Override
    public Mono<Long> getBalance(Long accountId) {
        return accountRepository.findById(accountId)
                .map(Account::getBalance);
    }

    public Mono<PaymentResponse> withdraw1(Long accountId, Long sum) {
        if (sum == null || sum <= 0) {
            return Mono.just(new PaymentResponse(PaymentResponse.StatusEnum.ERROR,
                                                 "Сумма платежа должна быть положительной"));
        }
        return accountRepository.withdrawIfEnough(accountId, sum)
                .flatMap(updated -> updated > 0
                        ? Mono.just(new PaymentResponse(PaymentResponse.StatusEnum.SUCCESS, "Успешная оплата"))
                        : accountRepository.existsById(accountId)
                        .flatMap(exists -> exists
                                ? Mono.just(new PaymentResponse(PaymentResponse.StatusEnum.ERROR,
                                                                "Недостаточно средств на балансе"))
                                : Mono.just(new PaymentResponse(PaymentResponse.StatusEnum.ERROR,
                                                                "Счёт не найден : " + accountId))));
    }

    @Override
    @Transactional
    public Mono<PaymentResponse> withdraw(Long accountId, UUID attemptId, Long sum) {
        if (sum == null || sum <= 0) {
            return Mono.just(new PaymentResponse(PaymentResponse.StatusEnum.ERROR,
                                                 "Сумма платежа должна быть положительной"));
        }
        return paymentRepository.insertIfAbsent(attemptId, accountId, sum)   // ON CONFLICT DO NOTHING
                .flatMap(inserted -> inserted > 0
                        ? processPayment(accountId, attemptId, sum)
                        : paymentRepository.findByAttemptId(attemptId)
                        .map(this::toResponse));
    }

    private Mono<PaymentResponse> processPayment(Long accountId, UUID attemptId, Long sum) {
        return accountRepository.withdrawIfEnough(accountId, sum)
                .flatMap(updated -> finalizePayment(attemptId,
                                                    updated > 0
                                                            ? new PaymentResponse(PaymentResponse.StatusEnum.SUCCESS, "Успешная оплата")
                                                            : new PaymentResponse(PaymentResponse.StatusEnum.ERROR, "Недостаточно средств на балансе")));
    }

    private Mono<PaymentResponse> finalizePayment(UUID attemptId, PaymentResponse result) {
        return paymentRepository.updateResult(attemptId, PaymentStatus.fromResponseStatus(result.getStatus()), result.getMessage())
                .thenReturn(result);
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(payment.getStatus().getResponseStatus(), payment.getMessage());
    }


}
