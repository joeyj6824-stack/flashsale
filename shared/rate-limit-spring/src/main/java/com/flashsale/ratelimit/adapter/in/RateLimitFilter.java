package com.flashsale.ratelimit.adapter.in;

import com.flashsale.ratelimit.config.RateLimitProperties;
import com.flashsale.ratelimit.port.RateLimitDeniedHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties rateLimitProperties;
    private final Resilience4jRateLimitService rateLimitService;
    private final RateLimitDeniedHandler deniedHandler;

    public RateLimitFilter(
            RateLimitProperties rateLimitProperties,
            Resilience4jRateLimitService rateLimitService,
            RateLimitDeniedHandler deniedHandler) {
        this.rateLimitProperties = rateLimitProperties;
        this.rateLimitService = rateLimitService;
        this.deniedHandler = deniedHandler;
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
        if (!rateLimitService.tryAcquire(path, clientIp)) {
            int retryAfter = rateLimitService.retryAfterSeconds(path);
            deniedHandler.handle(response, path, retryAfter);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
