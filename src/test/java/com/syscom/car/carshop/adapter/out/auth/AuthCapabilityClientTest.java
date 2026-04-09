package com.syscom.car.carshop.adapter.out.auth;

import com.syscom.car.carshop.config.AuthClientProperties;
import com.syscom.car.carshop.domain.exception.AuthIntegrationException;
import com.syscom.car.carshop.domain.model.CouponCapabilityResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DisplayName("AuthCapabilityClient - Unit tests")
class AuthCapabilityClientTest {

    @Test
    @DisplayName("Should allow coupon when auth response contains capability")
    void verifyCouponCapability_ShouldReturnAllowed() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://auth.local").build();
        AuthCapabilityClient gateway = new AuthCapabilityClient(
                client,
                new AuthClientProperties("http://auth.local", "/api/auth/me", Duration.ofSeconds(1), Duration.ofSeconds(1)));

        server.expect(requestTo("http://auth.local/api/auth/me"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer access-token"))
                .andRespond(withSuccess("""
                        {
                          "capabilities": ["CAN_APPLY_COUPON"],
                          "missingRequirements": {
                            "applyCoupon": null
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        CouponCapabilityResult result = gateway.verifyCouponCapability("access-token");

        assertThat(result.canApplyCoupon()).isTrue();
        assertThat(result.message()).isEqualTo("Cupon permitido");
    }

    @Test
    @DisplayName("Should deny coupon when auth response misses capability")
    void verifyCouponCapability_ShouldReturnDenied() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://auth.local").build();
        AuthCapabilityClient gateway = new AuthCapabilityClient(
                client,
                new AuthClientProperties("http://auth.local", "/api/auth/me", Duration.ofSeconds(1), Duration.ofSeconds(1)));

        server.expect(requestTo("http://auth.local/api/auth/me"))
                .andRespond(withSuccess("""
                        {
                          "capabilities": [],
                          "missingRequirements": {
                            "applyCoupon": "Debes verificar tu cuenta"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        CouponCapabilityResult result = gateway.verifyCouponCapability("access-token");

        assertThat(result.canApplyCoupon()).isFalse();
        assertThat(result.message()).isEqualTo("Debes verificar tu cuenta");
    }

    @Test
    @DisplayName("Should throw AuthIntegrationException when auth endpoint fails")
    void verifyCouponCapability_ShouldThrowIntegrationException_WhenEndpointFails() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://auth.local").build();
        AuthCapabilityClient gateway = new AuthCapabilityClient(
                client,
                new AuthClientProperties("http://auth.local", "/api/auth/me", Duration.ofSeconds(1), Duration.ofSeconds(1)));

        server.expect(requestTo("http://auth.local/api/auth/me"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> gateway.verifyCouponCapability("access-token"))
                .isInstanceOf(AuthIntegrationException.class)
                .hasMessage("Error al consultar auth");
    }
}
