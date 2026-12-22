package com.example.customer_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class KeycloakConfig {

    @Bean
    public RestClient keycloakRestClient() {
        return RestClient.builder().build();
    }
}