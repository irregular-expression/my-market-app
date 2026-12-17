package ru.irrexp.practicum.mymarket.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Table;
import ru.irrexp.practicum.mymarket.enums.PaymentStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("purchase_attempts")
public class PurchaseAttempt implements Persistable<UUID> {

    @Id
    private UUID id;
    private Long accountId;
    private Long totalSum;
    private PaymentStatus status;
    private LocalDateTime createdAt;

    public PurchaseAttempt(Long accountId, long sum) {
         this.id = UUID.randomUUID();
         this.accountId = accountId;
         this.totalSum = sum;
         this.status = PaymentStatus.PENDING;
    }

    @Override
    public boolean isNew() {
        return true;
    }

}

