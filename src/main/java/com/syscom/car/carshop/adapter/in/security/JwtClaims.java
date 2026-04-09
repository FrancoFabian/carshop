package com.syscom.car.carshop.adapter.in.security;

public record JwtClaims(
        String ownerId,
        String subject,
        String tokenType,
        String audience) {
}
