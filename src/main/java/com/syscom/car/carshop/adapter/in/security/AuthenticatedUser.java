package com.syscom.car.carshop.adapter.in.security;

public record AuthenticatedUser(
        String ownerId,
        String subject,
        String accessToken) {
}
