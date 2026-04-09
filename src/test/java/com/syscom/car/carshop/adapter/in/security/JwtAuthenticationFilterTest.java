package com.syscom.car.carshop.adapter.in.security;

import com.syscom.car.carshop.config.SecurityProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenService jwtTokenService;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtAuthenticationFilter(jwtTokenService, new SecurityProperties("X-Client-Id", "X-Client"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Refresh token used as bearer must not authenticate")
    void refreshTokenMustNotAuthenticate() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cart");
        request.addHeader("Authorization", "Bearer refresh-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenService.parseValidatedClaims("refresh-token"))
                .thenReturn(new JwtClaims("42", "user@example.com", "refresh", "client-id"));

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("Access token authenticates request")
    void accessTokenAuthenticates() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cart");
        request.addHeader("Authorization", "Bearer access-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenService.parseValidatedClaims("access-token"))
                .thenReturn(new JwtClaims("42", "user@example.com", JwtTokenService.ACCESS_TOKEN_TYPE, "client-id"));

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal())
                .isEqualTo(new AuthenticatedUser("42", "user@example.com", "access-token"));
    }

    @Test
    @DisplayName("Access token with audience mismatch must not authenticate")
    void accessTokenWithAudienceMismatchMustNotAuthenticate() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cart");
        request.addHeader("Authorization", "Bearer access-token");
        request.addHeader("X-Client-Id", "web-client");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenService.parseValidatedClaims("access-token"))
                .thenReturn(new JwtClaims("42", "user@example.com", JwtTokenService.ACCESS_TOKEN_TYPE, "mobile-client"));

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("Array-like audience authenticates when clientId is contained")
    void accessTokenWithArrayAudienceMustAuthenticate() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cart");
        request.addHeader("Authorization", "Bearer access-token");
        request.addHeader("X-Client-Id", "  Web  ");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenService.parseValidatedClaims("access-token"))
                .thenReturn(new JwtClaims("42", "user@example.com", JwtTokenService.ACCESS_TOKEN_TYPE, "[web]"));

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }

    @Test
    @DisplayName("Request without Authorization header stays unauthenticated")
    void requestWithoutAuthorizationHeaderStaysUnauthenticated() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cart");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(jwtTokenService, never()).parseValidatedClaims(anyString());
    }
}
