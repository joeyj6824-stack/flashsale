package com.flashsale.auth.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.auth.infrastructure.adapter.in.web.ApiResponseBuilder;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import com.flashsale.auth.infrastructure.adapter.out.cache.RedisRateLimitAdapter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties rateLimitProperties;
    private final RedisRateLimitAdapter redisRateLimitAdapter;
    private final ApiResponseBuilder apiResponseBuilder;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(
            RateLimitProperties rateLimitProperties,
            RedisRateLimitAdapter redisRateLimitAdapter,
            ApiResponseBuilder apiResponseBuilder,
            ObjectMapper objectMapper) {
        this.rateLimitProperties = rateLimitProperties;
        this.redisRateLimitAdapter = redisRateLimitAdapter;
        this.apiResponseBuilder = apiResponseBuilder;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (!rateLimitProperties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String clientIp = resolveClientIp(request);
        if (!redisRateLimitAdapter.tryAcquire(path, clientIp)) {
            int retryAfter = redisRateLimitAdapter.retryAfterSeconds(path);
            writeRateLimitResponse(response, path, retryAfter);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeRateLimitResponse(HttpServletResponse response, String path, int retryAfterSeconds)
            throws IOException {
        ApiResponse body = apiResponseBuilder.buildRateLimit(path);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        objectMapper.writeValue(response.getOutputStream(), body);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
