package ru.irrexp.practicum.payment_service.repository;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.payment_service.entity.Account;

@Repository
public interface AccountRepository extends ReactiveCrudRepository<Account, Long> {

    @Modifying
    @Query("UPDATE accounts SET balance = balance - :sum WHERE id = :id AND balance >= :sum")
    Mono<Long> withdrawIfEnough(Long id, Long sum);
}
