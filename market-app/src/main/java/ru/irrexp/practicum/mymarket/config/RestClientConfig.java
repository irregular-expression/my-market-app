package ru.irrexp.practicum.mymarket.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
import ru.irrexp.practicum.market_app.api.BalanceApi;
import ru.irrexp.practicum.market_app.client.ApiClient;

@Configuration
@Slf4j
public class RestClientConfig {

    @Bean
    public BalanceApi balanceApi(@Value("${mymarket.payment.base-url}") String baseUrl) {
        WebClient webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
        var apiClient = new ApiClient(webClient);
        apiClient.setBasePath(baseUrl);
        return new BalanceApi(apiClient);
    }

}
