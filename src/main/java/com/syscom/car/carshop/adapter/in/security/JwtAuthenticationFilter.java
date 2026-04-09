package com.syscom.car.carshop.adapter.in.security;

import com.syscom.car.carshop.config.SecurityProperties;
import jakarta.annotation.Nonnull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtTokenService jwtTokenService;
    private final SecurityProperties securityProperties;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService, SecurityProperties securityProperties) {
        this.jwtTokenService = jwtTokenService;
        this.securityProperties = securityProperties;
    }

    @Override
    protected void doFilterInternal(
            @Nonnull HttpServletRequest request,
            @Nonnull HttpServletResponse response,
            @Nonnull FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorization.substring(7);
        try {
            JwtClaims claims = jwtTokenService.parseValidatedClaims(token);
            if (!JwtTokenService.ACCESS_TOKEN_TYPE.equals(claims.tokenType())) {
                filterChain.doFilter(request, response);
                return;
            }

            String requestClientId = JwtAudienceUtils.trimToNull(request.getHeader(securityProperties.audienceHeaderName()));
            if (requestClientId == null) {
                requestClientId = JwtAudienceUtils.trimToNull(request.getHeader(securityProperties.fallbackAudienceHeaderName()));
            }
            if (requestClientId != null && claims.audience() != null
                    && !JwtAudienceUtils.matchesClientId(requestClientId, claims.audience())) {
                filterChain.doFilter(request, response);
                return;
            }

            if (claims.ownerId() == null || claims.ownerId().isBlank()) {
                filterChain.doFilter(request, response);
                return;
            }

            AuthenticatedUser principal = new AuthenticatedUser(claims.ownerId(), claims.subject(), token);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    token,
                    List.of(new SimpleGrantedAuthority("ROLE_USER")));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (Exception ex) {
            log.debug("JWT authentication skipped: {}", ex.getMessage());
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
