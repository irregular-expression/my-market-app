package ru.irrexp.practicum.mymarket.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.relational.core.mapping.Table;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("attempt_items")
public class AttemptItem {

    private UUID attemptId;
    private Long itemId;
    private Long price;
    private Integer count;

}
