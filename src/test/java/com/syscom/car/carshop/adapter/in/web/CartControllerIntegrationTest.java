package com.syscom.car.carshop.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.syscom.car.carshop.adapter.in.security.JwtClaims;
import com.syscom.car.carshop.adapter.in.security.JwtTokenService;
import com.syscom.car.carshop.adapter.out.persistence.repository.SpringDataShoppingCouponRepository;
import com.syscom.car.carshop.adapter.out.persistence.repository.SpringDataShoppingCartRepository;
import com.syscom.car.carshop.adapter.in.web.dto.CartCouponResponse;
import com.syscom.car.carshop.adapter.in.web.dto.CartItemResponse;
import com.syscom.car.carshop.adapter.in.web.dto.CartResponse;
import com.syscom.car.carshop.adapter.in.web.dto.CartTotalsResponse;
import com.syscom.car.carshop.adapter.in.web.dto.ProductPricesResponse;
import com.syscom.car.carshop.domain.exception.CatalogIntegrationException;
import com.syscom.car.carshop.domain.exception.CartIntegrityConflictException;
import com.syscom.car.carshop.domain.exception.CartItemNotFoundException;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.port.in.CartUseCase;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.interfaces.RSAPublicKey;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.jdbc.autoconfigure.DataSourceInitializationAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration,org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
        "spring.data.redis.repositories.enabled=false",
        "carshop.release.channel=stable",
        "carshop.release.version=test-build",
        "carshop.release.commit=abc123",
        "carshop.release.built-at=2026-04-02T19:00:00Z",
        "carshop.release.source=test-suite",
        "jwt.public.key=-----BEGIN PUBLIC KEY-----\nMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAsUg3BVIEbPakQXqOEtA0\nqWIRMd5EeuYuN9MIpWxmf2nO/fBPcfdp4mom54xCkutrCpbxcMtrXlu6K+F/EpyN\n284Do7dpTh9dBHpQlUJGtfa/QAGRajfoiFPkQEv+F6d7jMr5pQLBTf9RFKOw4WvN\ng+hgXc5VnZ/k0TIqJZHHpmPenDC0zplssCvWIxfkYA8zcrhEFInuax9vfQWHiOVV\n0/zP798VgvRgoKIGxotYKQZ4jBSRxTChiNPEsUn5QjjEtBGJf2jRadUimgs9UnZr\nWiSyk2I7V+OLibiCGdPYh33pobIOoHnHeOCaiMkPWsQubk8cnVgoeOV+jpBeHAJB\njwIDAQAB\n-----END PUBLIC KEY-----"
})
@DisplayName("CartController - Integration tests")
class CartControllerIntegrationTest {

    @TestConfiguration
    static class MockConfig {
        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }

        @Bean
        @Primary
        CartUseCase cartUseCase() {
            return mock(CartUseCase.class);
        }

        @Bean
        @Primary
        CartResponseAssembler cartResponseAssembler() {
            return mock(CartResponseAssembler.class);
        }

        @Bean
        @Primary
        JwtTokenService jwtTokenService() {
            return mock(JwtTokenService.class);
        }

        @Bean
        @Primary
        SpringDataShoppingCartRepository springDataShoppingCartRepository() {
            return mock(SpringDataShoppingCartRepository.class);
        }

        @Bean
        @Primary
        SpringDataShoppingCouponRepository springDataShoppingCouponRepository() {
            return mock(SpringDataShoppingCouponRepository.class);
        }

        @Bean
        @Primary
        EntityManager entityManager() {
            return mock(EntityManager.class);
        }

        @Bean
        @Primary
        TransactionTemplate transactionTemplate() {
            return mock(TransactionTemplate.class);
        }

        @Bean
        @Primary
        RSAPublicKey jwtPublicKey() {
            return mock(RSAPublicKey.class);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CartUseCase cartUseCase;

    @Autowired
    private CartResponseAssembler cartResponseAssembler;

    @Autowired
    private JwtTokenService jwtTokenService;

    @BeforeEach
    void setUp() {
        reset(cartUseCase, cartResponseAssembler, jwtTokenService);
    }

    @Test
    @DisplayName("GET /api/cart/release returns public release diagnostics")
    void getReleaseReturnsBuildDiagnostics() throws Exception {
        mockMvc.perform(get("/api/cart/release"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("carshop"))
                .andExpect(jsonPath("$.channel").value("stable"))
                .andExpect(jsonPath("$.version").value("test-build"))
                .andExpect(jsonPath("$.commit").value("abc123"))
                .andExpect(jsonPath("$.source").value("test-suite"))
                .andExpect(jsonPath("$.cartFixRevision").value("cart-entity-manager-flush-v2"))
                .andExpect(jsonPath("$.quantityUpdateFixEnabled").value(true));
    }

    @Test
    @DisplayName("GET /api/cart without bearer returns 401")
    void getCartWithoutBearerReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/cart with valid bearer returns cart")
    void getCartWithBearerReturnsCart() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        Cart cart = Cart.empty("42");
        given(cartUseCase.getCart("42")).willReturn(cart);
        given(cartResponseAssembler.toResponse(cart)).willReturn(sampleResponse());

        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer access-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.items[0].producto_id").value("SKU-1"))
                .andExpect(jsonPath("$.totals.totalAmountCents").value(114_900L));
    }

    @Test
    @DisplayName("POST /api/cart/items adds item")
    void addItemReturnsUpdatedCart() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        Cart cart = Cart.empty("42");
        given(cartUseCase.addItem("42", "access-token", "SKU-1", 1)).willReturn(cart);
        given(cartResponseAssembler.toResponse(cart)).willReturn(sampleResponse());

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer access-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "producto_id": "SKU-1",
                                  "quantity": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].titulo").value("Laptop"));
    }

    @Test
    @DisplayName("PUT /api/cart/items/{productoId} updates quantity")
    void updateItemReturnsUpdatedCart() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        Cart cart = Cart.empty("42");
        given(cartUseCase.updateItemQuantity("42", "SKU-1", 3)).willReturn(cart);
        given(cartResponseAssembler.toResponse(cart)).willReturn(sampleResponse());

        mockMvc.perform(put("/api/cart/items/SKU-1")
                        .header("Authorization", "Bearer access-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantity": 3
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(1));
    }

    @Test
    @DisplayName("DELETE /api/cart/items/{productoId} removes item")
    void deleteItemReturnsUpdatedCart() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        Cart cart = Cart.empty("42");
        given(cartUseCase.removeItem("42", "SKU-1")).willReturn(cart);
        given(cartResponseAssembler.toResponse(cart)).willReturn(sampleResponse());

        mockMvc.perform(delete("/api/cart/items/SKU-1")
                        .header("Authorization", "Bearer access-token"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("DELETE /api/cart clears cart")
    void clearCartReturnsUpdatedCart() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        Cart cart = Cart.empty("42");
        given(cartUseCase.clearCart("42")).willReturn(cart);
        given(cartResponseAssembler.toResponse(cart)).willReturn(sampleResponse());

        mockMvc.perform(delete("/api/cart")
                        .header("Authorization", "Bearer access-token"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /api/cart/coupon applies coupon")
    void applyCouponReturnsUpdatedCart() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        Cart cart = Cart.empty("42");
        given(cartUseCase.applyCoupon("42", "access-token", "WELCOME10")).willReturn(cart);
        given(cartResponseAssembler.toResponse(cart)).willReturn(sampleResponse());

        mockMvc.perform(post("/api/cart/coupon")
                        .header("Authorization", "Bearer access-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "WELCOME10"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coupon.code").value("WELCOME10"));
    }

    @Test
    @DisplayName("POST /api/cart/items with invalid quantity returns 400")
    void addItemWithInvalidQuantityReturnsBadRequest() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer access-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "producto_id": "SKU-1",
                                  "quantity": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.quantity").value("quantity debe ser mayor a 0"));
    }

    @Test
    @DisplayName("DELETE /api/cart/items/{productoId} returns 404 when item does not exist")
    void deleteItemReturnsNotFound() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        given(cartUseCase.removeItem("42", "SKU-404"))
                .willThrow(new CartItemNotFoundException("Item no encontrado en el carrito"));

        mockMvc.perform(delete("/api/cart/items/SKU-404")
                        .header("Authorization", "Bearer access-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Item no encontrado en el carrito"));
    }

    @Test
    @DisplayName("POST /api/cart/items returns 502 when catalog integration fails")
    void addItemReturnsBadGatewayWhenCatalogFails() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        given(cartUseCase.addItem(anyString(), anyString(), anyString(), anyInt()))
                .willThrow(new CatalogIntegrationException("Error al consultar catalogo"));

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer access-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "producto_id": "SKU-1",
                                  "quantity": 1
                                }
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Error al consultar catalogo"));
    }

    @Test
    @DisplayName("POST /api/cart/items returns 409 with integrity-specific message")
    void addItemReturnsConflictWhenIntegrityFails() throws Exception {
        given(jwtTokenService.parseValidatedClaims("access-token"))
                .willReturn(new JwtClaims("42", "user@example.com", "access", null));
        given(cartUseCase.addItem(anyString(), anyString(), anyString(), anyInt()))
                .willThrow(new CartIntegrityConflictException("El carrito no se pudo guardar por un conflicto de integridad."));

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer access-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "producto_id": "SKU-1",
                                  "quantity": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("El carrito no se pudo guardar por un conflicto de integridad."));
    }

    private CartResponse sampleResponse() {
        return new CartResponse(
                List.of(new CartItemResponse(
                        "SKU-1",
                        "Laptop",
                        "Dell",
                        "XPS",
                        "https://img",
                        1,
                        new ProductPricesResponse(
                                java.math.BigDecimal.valueOf(999.99),
                                java.math.BigDecimal.valueOf(1100.00),
                                java.math.BigDecimal.valueOf(999.99),
                                java.math.BigDecimal.valueOf(1200.00)),
                        99_999L,
                        99_999L)),
                1,
                new CartTotalsResponse("MXN", 99_999L, 14_901L, 15_848L, 0L, 114_900L),
                new CartCouponResponse("WELCOME10", "PERCENT", 10, true, "Cupon aplicado"));
    }
}
