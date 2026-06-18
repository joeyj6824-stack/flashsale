package com.flashsale.flashsale.infrastructure.adapter.in.messaging;

import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import com.flashsale.flashsale.application.port.out.OutboxPort;
import com.flashsale.flashsale.application.port.out.StockReservePort;
import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.OrderStatus;
import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.FlashSaleOrderJpaRepository;
import com.flashsale.flashsale.infrastructure.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OutboxDlqConsumer {

    private static final Logger log = LoggerFactory.getLogger(OutboxDlqConsumer.class);

    private final OutboxPort outboxPort;
    private final StockReservePort stockReservePort;
    private final FlashSaleOrderJpaRepository flashSaleOrderJpaRepository;

    public OutboxDlqConsumer(
            OutboxPort outboxPort,
            StockReservePort stockReservePort,
            FlashSaleOrderJpaRepository flashSaleOrderJpaRepository) {
        this.outboxPort = outboxPort;
        this.stockReservePort = stockReservePort;
        this.flashSaleOrderJpaRepository = flashSaleOrderJpaRepository;
    }

    @RabbitListener(queues = RabbitMqConfig.INVENTORY_DLQ)
    public void consume(OrderCreatedEvent event) {
        if (!outboxPort.markFailedIfPublished(event.purchaseId(), Instant.now())) {
            log.info("skip DLQ handling purchaseId={} outbox not PUBLISHED", event.purchaseId());
            return;
        }
        flashSaleOrderJpaRepository.updateStatus(event.purchaseId(), OrderStatus.FAILED.name());
        stockReservePort.compensate(
                FlashSaleId.of(event.slotId()),
                ProductId.of(event.itemId()),
                UserId.of(event.userId()),
                event.priceMinor());
        log.warn("purchase moved to FAILED and compensated purchaseId={}", event.purchaseId());
    }
}
