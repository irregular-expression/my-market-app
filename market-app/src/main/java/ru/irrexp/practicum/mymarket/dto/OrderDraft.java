package ru.irrexp.practicum.mymarket.dto;

import ru.irrexp.practicum.mymarket.entity.CartItem;
import ru.irrexp.practicum.mymarket.entity.OrderItem;

import java.util.List;

public record OrderDraft(List<OrderItem> orderItems,
                         List<CartItem> cartItems,
                         long totalSum) {
}
