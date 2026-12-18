package ru.irrexp.practicum.mymarket.dto;

import ru.irrexp.practicum.mymarket.entity.AttemptItem;
import ru.irrexp.practicum.mymarket.enums.PaymentStatus;

import java.util.List;
import java.util.UUID;

public record AttemptDraft(UUID attemptId,
                           Long accountId,
                           Long totalSum,
                           PaymentStatus status,
                           OrderDraft order,
                           List<AttemptItem> items) {

}
