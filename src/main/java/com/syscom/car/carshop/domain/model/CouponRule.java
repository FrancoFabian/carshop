package com.syscom.car.carshop.domain.model;

import java.time.Instant;

public record CouponRule(
        String code,
        DiscountType discountType,
        int discountValue,
        long minSubtotalAmountCents,
        Instant validFrom,
        Instant validUntil,
        boolean active) {
}
