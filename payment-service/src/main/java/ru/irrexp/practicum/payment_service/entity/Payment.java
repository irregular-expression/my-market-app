package ru.irrexp.practicum.payment_service.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;
import ru.irrexp.practicum.payment_service.enums.PaymentStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("payments")
public class Payment {

    @Id
    private Long id;
    private UUID attemptId;
    private Long accountId;
    private Long sum;
    private PaymentStatus status;
    private String message;
    private LocalDateTime createdAt;
}
