package com.flashsale.flashsale.infrastructure.adapter.in.messaging;

import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import com.flashsale.flashsale.infrastructure.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OrderCreatedRabbitConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedRabbitConsumer.class);

    private final OrderCreatedHandler orderCreatedHandler;

    public OrderCreatedRabbitConsumer(OrderCreatedHandler orderCreatedHandler) {
        this.orderCreatedHandler = orderCreatedHandler;
    }

    @RabbitListener(queues = RabbitMqConfig.INVENTORY_QUEUE)
    public void consume(OrderCreatedEvent event) {
        orderCreatedHandler.handle(event);
        log.info("inventory sync completed purchaseId={}", event.purchaseId());
    }
}
