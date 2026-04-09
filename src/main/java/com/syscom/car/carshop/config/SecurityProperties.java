package com.syscom.car.carshop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "carshop.security")
public record SecurityProperties(
        String audienceHeaderName,
        String fallbackAudienceHeaderName) {
}
