package com.syscom.car.carshop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "carshop.checkout")
public record CheckoutProperties(
        String currency,
        int maxQuantityPerItem,
        ShippingProperties shipping,
        TaxProperties tax) {

    public record ShippingProperties(
            long baseAmountCents,
            long freeThresholdCents) {
    }

    public record TaxProperties(
            int rateBps) {
    }
}
