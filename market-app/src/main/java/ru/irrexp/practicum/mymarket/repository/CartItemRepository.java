package ru.irrexp.practicum.mymarket.repository;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import ru.irrexp.practicum.mymarket.entity.CartItem;
import reactor.core.publisher.Mono;

@Repository
public interface CartItemRepository extends ReactiveCrudRepository<CartItem, Long> {

    Mono<CartItem> findByItemId(Long itemId);

    @Query("""
            INSERT INTO cart_items (item_id, count)
            VALUES (:itemId, 1)
            ON CONFLICT (item_id) DO UPDATE
            SET count = cart_items.count + 1
            """)
    Mono<Void> upsertIncrement(Long itemId);

    @Query("SELECT * FROM cart_items WHERE item_id = :itemId FOR UPDATE")
    Mono<CartItem> findByItemIdForUpdate(Long itemId);
}

