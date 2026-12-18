package ru.irrexp.practicum.payment_service.enums;

import ru.irrexp.practicum.payment_service.server.domain.PaymentResponse;

public enum PaymentStatus {
    SUCCESS,
    PENDING,
    ERROR;

    public PaymentResponse.StatusEnum getResponseStatus() {
        return switch (this) {
            case SUCCESS -> PaymentResponse.StatusEnum.SUCCESS;
            case ERROR -> PaymentResponse.StatusEnum.ERROR;
            default -> null;
        };
    }

    public static PaymentStatus fromResponseStatus(PaymentResponse.StatusEnum statusEnum) {
        return switch (statusEnum) {
            case PaymentResponse.StatusEnum.SUCCESS -> SUCCESS;
            case PaymentResponse.StatusEnum.ERROR -> ERROR;
        };
    }
}

