package com.syscom.car.carshop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "carshop.auth")
public record AuthClientProperties(
        String baseUrl,
        String mePath,
        Duration connectTimeout,
        Duration readTimeout) {
}
