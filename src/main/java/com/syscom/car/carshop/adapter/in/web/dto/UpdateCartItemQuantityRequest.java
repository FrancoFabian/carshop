package com.syscom.car.carshop.adapter.in.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateCartItemQuantityRequest(
        @Min(value = 1, message = "quantity debe ser mayor a 0")
        @Max(value = 50, message = "quantity excede el maximo permitido")
        int quantity) {
}
