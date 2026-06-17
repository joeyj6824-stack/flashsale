package com.flashsale.auth.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "auth.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;
    private Map<String, EndpointLimit> limits = new LinkedHashMap<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, EndpointLimit> getLimits() {
        return limits;
    }

    public void setLimits(Map<String, EndpointLimit> limits) {
        this.limits = limits;
    }

    public static class EndpointLimit {

        private String path;
        private int limitForPeriod = 10;
        private int refreshPeriodSeconds = 60;

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public int getLimitForPeriod() {
            return limitForPeriod;
        }

        public void setLimitForPeriod(int limitForPeriod) {
            this.limitForPeriod = limitForPeriod;
        }

        public int getRefreshPeriodSeconds() {
            return refreshPeriodSeconds;
        }

        public void setRefreshPeriodSeconds(int refreshPeriodSeconds) {
            this.refreshPeriodSeconds = refreshPeriodSeconds;
        }
    }
}
