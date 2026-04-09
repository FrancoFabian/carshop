package com.syscom.car.carshop.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ApplyCouponRequest(
        @NotBlank(message = "code es requerido")
        String code) {
}
