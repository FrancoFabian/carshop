package com.syscom.car.carshop.domain.model;

public record ProductSnapshot(
        String productId,
        String title,
        String brand,
        String model,
        String imageUrl) {
}
