package com.syscom.car.carshop.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AddCartItemRequest(
        @JsonProperty("producto_id")
        @NotBlank(message = "producto_id es requerido")
        String productoId,
        @Min(value = 1, message = "quantity debe ser mayor a 0")
        @Max(value = 50, message = "quantity excede el maximo permitido")
        int quantity) {
}
