package com.syscom.car.carshop.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record ProductPricesResponse(
        @JsonProperty("precio_1")
        BigDecimal precio1,
        @JsonProperty("precio_especial")
        BigDecimal precioEspecial,
        @JsonProperty("precio_descuento")
        BigDecimal precioDescuento,
        @JsonProperty("precio_lista")
        BigDecimal precioLista) {
}
