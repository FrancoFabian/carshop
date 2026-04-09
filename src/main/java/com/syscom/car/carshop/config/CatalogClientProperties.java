package com.syscom.car.carshop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "carshop.catalog")
public record CatalogClientProperties(
        String baseUrl,
        String graphqlPath,
        Duration connectTimeout,
        Duration readTimeout) {
}
