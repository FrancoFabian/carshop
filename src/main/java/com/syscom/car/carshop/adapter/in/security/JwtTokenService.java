package com.syscom.car.carshop.adapter.in.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Component;

import java.security.interfaces.RSAPublicKey;
import java.util.Collection;
import java.util.stream.Collectors;

@Component
public class JwtTokenService {

    public static final String ACCESS_TOKEN_TYPE = "access";

    private final RSAPublicKey publicKey;

    public JwtTokenService(RSAPublicKey publicKey) {
        this.publicKey = publicKey;
    }

    public JwtClaims parseValidatedClaims(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Object rawOwnerId = claims.get("userId");
        String ownerId = rawOwnerId == null ? null : rawOwnerId.toString();
        Object rawAudience = claims.get("aud");

        return new JwtClaims(
                ownerId,
                claims.getSubject(),
                claims.get("typ", String.class),
                toAudienceString(rawAudience));
    }

    private String toAudienceString(Object rawAudience) {
        if (rawAudience == null) {
            return null;
        }
        if (rawAudience instanceof String audience) {
            return audience;
        }
        if (rawAudience instanceof Collection<?> collection) {
            return collection.stream()
                    .map(Object::toString)
                    .collect(Collectors.joining(","));
        }
        return rawAudience.toString();
    }
}
