package com.flashsale.flashsale.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.flashsale.infrastructure.adapter.in.web.ApiResponseBuilder;
import com.flashsale.flashsale.infrastructure.adapter.in.web.response.ApiResponse;
import com.flashsale.ratelimit.port.RateLimitDeniedHandler;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class FlashSaleRateLimitDeniedHandler implements RateLimitDeniedHandler {

    private final ApiResponseBuilder apiResponseBuilder;
    private final ObjectMapper objectMapper;

    public FlashSaleRateLimitDeniedHandler(ApiResponseBuilder apiResponseBuilder, ObjectMapper objectMapper) {
        this.apiResponseBuilder = apiResponseBuilder;
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletResponse response, String path, int retryAfterSeconds) throws IOException {
        ApiResponse body = apiResponseBuilder.buildRateLimit(path);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
