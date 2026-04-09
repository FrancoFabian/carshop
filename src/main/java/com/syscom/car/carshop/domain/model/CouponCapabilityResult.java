package com.syscom.car.carshop.domain.model;

public record CouponCapabilityResult(
        boolean canApplyCoupon,
        String message) {
}
