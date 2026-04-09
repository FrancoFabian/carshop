package com.syscom.car.carshop.adapter.in.web.dto;

import java.util.List;

public record CartResponse(
        List<CartItemResponse> items,
        int count,
        CartTotalsResponse totals,
        CartCouponResponse coupon) {
}
