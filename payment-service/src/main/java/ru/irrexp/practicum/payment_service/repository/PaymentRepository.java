package ru.irrexp.practicum.payment_service.repository;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.payment_service.entity.Payment;
import ru.irrexp.practicum.payment_service.enums.PaymentStatus;

import java.util.UUID;

@Repository
public interface PaymentRepository extends ReactiveCrudRepository<Payment, Long> {

    @Modifying
    @Query("""
        INSERT INTO payments (attempt_id, account_id, sum, status, message)
        VALUES (:attemptId, :accountId, :sum, 'PENDING', NULL)
        ON CONFLICT (attempt_id) DO NOTHING
        """)
    Mono<Long> insertIfAbsent(UUID attemptId, Long accountId, Long sum);

    Mono<Payment> findByAttemptId(UUID attemptId);

    @Modifying
    @Query("UPDATE payments SET status = :status, message = :message WHERE attempt_id = :attemptId")
    Mono<Void> updateResult(UUID attemptId, PaymentStatus status, String message);
}
