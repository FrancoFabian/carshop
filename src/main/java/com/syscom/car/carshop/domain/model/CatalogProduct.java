package com.syscom.car.carshop.domain.model;

public record CatalogProduct(
        ProductSnapshot product,
        PriceSnapshot prices) {
}
