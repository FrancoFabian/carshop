package com.syscom.car.carshop.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CartItemResponse(
        @JsonProperty("producto_id")
        String productoId,
        String titulo,
        String marca,
        String modelo,
        @JsonProperty("img_portada")
        String imgPortada,
        int quantity,
        ProductPricesResponse precios,
        long unitAmountCents,
        long subtotalAmountCents) {
}
