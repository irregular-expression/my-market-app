package ru.irrexp.practicum.mymarket.repository;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.mymarket.entity.PurchaseAttempt;
import ru.irrexp.practicum.mymarket.enums.PaymentStatus;

import java.util.UUID;

public interface AttemptRepository extends ReactiveCrudRepository<PurchaseAttempt, Long> {

    @Modifying
    @Query("UPDATE purchase_attempts SET status = :status WHERE id = :id")
    Mono<Void> updateStatus(UUID id, PaymentStatus status);

    Mono<PurchaseAttempt> findById(UUID id);

}
