package com.syscom.car.carshop.adapter.out.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.syscom.car.carshop.config.AuthClientProperties;
import com.syscom.car.carshop.domain.exception.AuthIntegrationException;
import com.syscom.car.carshop.domain.model.CouponCapabilityResult;
import com.syscom.car.carshop.domain.port.out.AuthCapabilityGateway;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Set;

@Component
public class AuthCapabilityClient implements AuthCapabilityGateway {

    private final RestClient restClient;
    private final AuthClientProperties properties;

    public AuthCapabilityClient(RestClient authRestClient, AuthClientProperties properties) {
        this.restClient = authRestClient;
        this.properties = properties;
    }

    @Override
    public CouponCapabilityResult verifyCouponCapability(String accessToken) {
        try {
            UserMeResponse response = restClient.get()
                    .uri(properties.mePath())
                    .accept(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(UserMeResponse.class);

            if (response == null) {
                throw new AuthIntegrationException("Auth sin respuesta", null);
            }

            boolean canApplyCoupon = response.capabilities != null && response.capabilities.contains("CAN_APPLY_COUPON");
            String message = canApplyCoupon
                    ? "Cupon permitido"
                    : response.missingRequirements != null ? response.missingRequirements.applyCoupon : "No autorizado para aplicar cupon";
            return new CouponCapabilityResult(canApplyCoupon, message);
        } catch (RestClientException ex) {
            throw new AuthIntegrationException("Error al consultar auth", ex);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UserMeResponse {
        public Set<String> capabilities;
        public MissingRequirements missingRequirements;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MissingRequirements {
        public String applyCoupon;
    }
}
