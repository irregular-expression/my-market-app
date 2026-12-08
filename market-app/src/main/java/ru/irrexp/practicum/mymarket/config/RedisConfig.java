package ru.irrexp.practicum.mymarket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import ru.irrexp.practicum.mymarket.dto.ItemDto;

@Configuration
public class RedisConfig {

    @Bean
    public ReactiveRedisTemplate<String, ItemDto> itemRedisTemplate(
            ReactiveRedisConnectionFactory factory) {

        RedisSerializer<ItemDto> valueSerializer =
                new JacksonJsonRedisSerializer<>(ItemDto.class);

        RedisSerializationContext<String, ItemDto> context =
                RedisSerializationContext
                        .<String, ItemDto>newSerializationContext(RedisSerializer.string())
                        .value(valueSerializer)
                        .build();

        return new ReactiveRedisTemplate<>(factory, context);
    }
}

