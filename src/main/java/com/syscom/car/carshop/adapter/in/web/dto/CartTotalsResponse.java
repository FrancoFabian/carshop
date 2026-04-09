package com.syscom.car.carshop.adapter.in.web.dto;

public record CartTotalsResponse(
        String currency,
        long subtotalAmountCents,
        long shippingAmountCents,
        long taxAmountCents,
        long discountAmountCents,
        long totalAmountCents) {
}
