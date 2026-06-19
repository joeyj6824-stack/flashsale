package com.flashsale.flashsale.infrastructure.adapter.in.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.flashsale.application.port.out.TokenValidatorPort;
import com.flashsale.flashsale.infrastructure.adapter.in.web.ApiResponseBuilder;
import com.flashsale.flashsale.infrastructure.adapter.in.web.response.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PURCHASE_PATH = "/flashsale/purchase";
    private static final String ORDERS_PATH_PREFIX = "/flashsale/orders/";

    private final TokenValidatorPort tokenValidatorPort;
    private final ApiResponseBuilder apiResponseBuilder;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            TokenValidatorPort tokenValidatorPort,
            ApiResponseBuilder apiResponseBuilder,
            ObjectMapper objectMapper) {
        this.tokenValidatorPort = tokenValidatorPort;
        this.apiResponseBuilder = apiResponseBuilder;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!requiresAuth(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = extractBearerToken(request.getHeader(HttpHeaders.AUTHORIZATION));
        if (token == null) {
            writeUnauthorized(response, path, "Auth001", "missing bearer token");
            return;
        }

        try {
            var userId = tokenValidatorPort.parseAccessToken(token);
            JwtAuthentication authentication = new JwtAuthentication(userId, token);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (IllegalArgumentException exception) {
            writeUnauthorized(response, path, "Auth002", "invalid access token");
        }
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        return token.isEmpty() ? null : token;
    }

    private void writeUnauthorized(HttpServletResponse response, String path, String errorId, String error)
            throws IOException {
        ApiResponse body = apiResponseBuilder.buildSimpleError(HttpStatus.UNAUTHORIZED.value(), path, errorId, error);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), body);
    }

    private boolean requiresAuth(String path) {
        return PURCHASE_PATH.equals(path) || path.startsWith(ORDERS_PATH_PREFIX);
    }
}
