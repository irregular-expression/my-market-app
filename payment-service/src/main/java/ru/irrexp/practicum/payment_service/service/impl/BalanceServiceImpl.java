package ru.irrexp.practicum.payment_service.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.payment_service.entity.Account;
import ru.irrexp.practicum.payment_service.repository.AccountRepository;
import ru.irrexp.practicum.payment_service.server.domain.PaymentResponse;
import ru.irrexp.practicum.payment_service.service.BalanceService;

@Service
@RequiredArgsConstructor
public class BalanceServiceImpl implements BalanceService {

    private final AccountRepository accountRepository;

    @Override
    public Mono<Long> getBalance(Long accountId) {
        return accountRepository.findById(accountId)
                .map(Account::getBalance);
    }

    @Override
    public Mono<PaymentResponse> withdraw(Long accountId, Long sum) {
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

}
