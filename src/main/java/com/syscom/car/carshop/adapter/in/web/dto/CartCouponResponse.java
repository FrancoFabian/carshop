package com.syscom.car.carshop.adapter.in.web.dto;

public record CartCouponResponse(
        String code,
        String discountType,
        int discountValue,
        boolean applied,
        String message) {
}
