package ru.irrexp.practicum.mymarket.dto;

import ru.irrexp.practicum.mymarket.enums.ActionType;

public record UpdateCartRequest(
        long id,
        ActionType action
) {
}

