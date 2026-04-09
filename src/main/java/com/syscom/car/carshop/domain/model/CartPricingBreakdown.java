package com.syscom.car.carshop.domain.model;

public record CartPricingBreakdown(
        String currency,
        long subtotalAmountCents,
        long shippingAmountCents,
        long taxAmountCents,
        long discountAmountCents,
        long totalAmountCents,
        CouponEvaluation couponEvaluation) {
}
