package ru.irrexp.practicum.mymarket.dto;

import ru.irrexp.practicum.mymarket.entity.CartItem;
import ru.irrexp.practicum.mymarket.entity.Item;

import java.util.List;
import java.util.Map;

public record CartDraft(List<CartItem> cartItems, Map<Long, Item> itemMap) {
    public CartDraft(List<CartItem> cartItems) {
        this(cartItems, Map.of());
    }

    public CartDraft withItemMap(Map<Long, Item> itemMap) {
        return new CartDraft(cartItems, itemMap);
    }
}
