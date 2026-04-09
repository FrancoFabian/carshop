package com.syscom.car.carshop.domain.model;

public record CouponEvaluation(
        CouponRule couponRule,
        boolean applied,
        long discountAmountCents,
        String message) {
}
