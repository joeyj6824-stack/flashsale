package com.flashsale.flashsale.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "flash-sale.outbox")
public class OutboxProperties {

    private long pollIntervalMs = 1000;
    private int batchSize = 50;
    private boolean refundRedisBalanceOnFailed = true;

    public long getPollIntervalMs() {
        return pollIntervalMs;
    }

    public void setPollIntervalMs(long pollIntervalMs) {
        this.pollIntervalMs = pollIntervalMs;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public boolean isRefundRedisBalanceOnFailed() {
        return refundRedisBalanceOnFailed;
    }

    public void setRefundRedisBalanceOnFailed(boolean refundRedisBalanceOnFailed) {
        this.refundRedisBalanceOnFailed = refundRedisBalanceOnFailed;
    }
}
