package com.flashsale.ratelimit.port;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@FunctionalInterface
public interface RateLimitDeniedHandler {

    void handle(HttpServletResponse response, String path, int retryAfterSeconds) throws IOException;
}
