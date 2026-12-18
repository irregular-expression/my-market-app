package ru.irrexp.practicum.mymarket.repository;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.irrexp.practicum.mymarket.entity.AttemptItem;

import java.util.UUID;

public interface AttemptItemRepository extends ReactiveCrudRepository<AttemptItem, Long> {

    @Modifying
    @Query("DELETE FROM attempt_items WHERE attempt_id = :attemptId")
    Mono<Void> deleteAllByAttemptId(UUID attemptId);

    Flux<AttemptItem> findAllByAttemptId(UUID attemptId);

}
