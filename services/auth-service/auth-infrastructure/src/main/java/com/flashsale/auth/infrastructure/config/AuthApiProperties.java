package com.flashsale.auth.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "auth.api")
public class AuthApiProperties {

    private boolean exposeErrorMessage;

    public boolean isExposeErrorMessage() {
        return exposeErrorMessage;
    }

    public void setExposeErrorMessage(boolean exposeErrorMessage) {
        this.exposeErrorMessage = exposeErrorMessage;
    }
}
