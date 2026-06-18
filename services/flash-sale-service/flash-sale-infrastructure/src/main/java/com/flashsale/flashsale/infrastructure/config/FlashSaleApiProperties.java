package com.flashsale.flashsale.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "flash-sale.api")
public class FlashSaleApiProperties {

    private boolean exposeErrorMessage = true;

    public boolean isExposeErrorMessage() {
        return exposeErrorMessage;
    }

    public void setExposeErrorMessage(boolean exposeErrorMessage) {
        this.exposeErrorMessage = exposeErrorMessage;
    }
}
