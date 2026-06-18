package com.flashsale.auth.infrastructure.adapter.in.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.auth.infrastructure.adapter.in.web.ApiResponseBuilder;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import com.flashsale.auth.infrastructure.config.InternalApiProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {

    private static final String INTERNAL_PATH_PREFIX = "/auth/internal/";
    private static final String API_KEY_HEADER = "X-Internal-Api-Key";

    private final InternalApiProperties internalApiProperties;
    private final ApiResponseBuilder apiResponseBuilder;
    private final ObjectMapper objectMapper;

    public InternalApiKeyFilter(
            InternalApiProperties internalApiProperties,
            ApiResponseBuilder apiResponseBuilder,
            ObjectMapper objectMapper) {
        this.internalApiProperties = internalApiProperties;
        this.apiResponseBuilder = apiResponseBuilder;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith(INTERNAL_PATH_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String configuredKey = internalApiProperties.getApiKey();
        String providedKey = request.getHeader(API_KEY_HEADER);
        if (configuredKey == null || configuredKey.isBlank()
                || providedKey == null || !configuredKey.equals(providedKey)) {
            writeUnauthorized(response, path);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response, String path) throws IOException {
        ApiResponse body = apiResponseBuilder.buildSimpleError(
                HttpStatus.UNAUTHORIZED.value(),
                path,
                "Internal001",
                "invalid or missing internal api key");
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
