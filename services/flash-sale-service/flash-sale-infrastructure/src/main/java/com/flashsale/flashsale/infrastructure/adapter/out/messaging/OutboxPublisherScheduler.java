package com.flashsale.flashsale.infrastructure.adapter.out.messaging;

import com.flashsale.flashsale.application.port.out.OutboxPort;
import com.flashsale.flashsale.infrastructure.config.OutboxProperties;
import com.flashsale.flashsale.infrastructure.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class OutboxPublisherScheduler {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherScheduler.class);

    private final OutboxPort outboxPort;
    private final RabbitTemplate rabbitTemplate;
    private final OutboxProperties outboxProperties;

    public OutboxPublisherScheduler(
            OutboxPort outboxPort,
            RabbitTemplate rabbitTemplate,
            OutboxProperties outboxProperties) {
        this.outboxPort = outboxPort;
        this.rabbitTemplate = rabbitTemplate;
        this.outboxProperties = outboxProperties;
    }

    @Scheduled(fixedDelayString = "${flash-sale.outbox.poll-interval-ms:1000}")
    public void publishPendingEvents() {
        List<OutboxPort.OutboxMessage> pending = outboxPort.findPending(outboxProperties.getBatchSize());
        for (OutboxPort.OutboxMessage message : pending) {
            publishOne(message);
        }
    }

    private void publishOne(OutboxPort.OutboxMessage message) {
        Instant publishedAt = Instant.now();
        if (!outboxPort.markPublishedIfPending(message.purchaseId(), publishedAt)) {
            return;
        }
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.ORDERS_EXCHANGE,
                    RabbitMqConfig.ORDER_CREATED_ROUTING_KEY,
                    message.event());
            log.info("published order.created purchaseId={}", message.purchaseId());
        } catch (RuntimeException exception) {
            outboxPort.revertToPending(message.purchaseId());
            log.warn("failed to publish order.created purchaseId={}", message.purchaseId(), exception);
        }
    }
}
