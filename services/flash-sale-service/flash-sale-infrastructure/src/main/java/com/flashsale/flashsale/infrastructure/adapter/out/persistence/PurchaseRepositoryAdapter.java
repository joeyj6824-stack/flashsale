package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import com.flashsale.flashsale.application.dto.CreateOrderCommand;
import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import com.flashsale.flashsale.application.port.out.PurchaseRepositoryPort;
import com.flashsale.flashsale.domain.model.OrderStatus;
import com.flashsale.flashsale.domain.model.OutboxStatus;
import com.flashsale.flashsale.infrastructure.adapter.out.messaging.OrderCreatedEventCodec;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class PurchaseRepositoryAdapter implements PurchaseRepositoryPort {

    private static final String EVENT_TYPE = "order.created";

    private final FlashSaleOrderJpaRepository flashSaleOrderJpaRepository;
    private final PurchaseOutboxJpaRepository purchaseOutboxJpaRepository;
    private final OrderCreatedEventCodec orderCreatedEventCodec;

    public PurchaseRepositoryAdapter(
            FlashSaleOrderJpaRepository flashSaleOrderJpaRepository,
            PurchaseOutboxJpaRepository purchaseOutboxJpaRepository,
            OrderCreatedEventCodec orderCreatedEventCodec) {
        this.flashSaleOrderJpaRepository = flashSaleOrderJpaRepository;
        this.purchaseOutboxJpaRepository = purchaseOutboxJpaRepository;
        this.orderCreatedEventCodec = orderCreatedEventCodec;
    }

    @Override
    @Transactional
    public void saveOrderAndOutbox(CreateOrderCommand command, OrderCreatedEvent event) {
        Instant now = Instant.now();
        flashSaleOrderJpaRepository.save(new FlashSaleOrderJpaEntity(
                command.orderId().value(),
                command.userId().value(),
                command.flashSaleProductId(),
                1,
                command.totalAmount(),
                command.orderDate(),
                OrderStatus.PENDING.name(),
                now));
        purchaseOutboxJpaRepository.save(new PurchaseOutboxJpaEntity(
                event.purchaseId(),
                event.itemId(),
                OutboxStatus.PENDING.name(),
                EVENT_TYPE,
                orderCreatedEventCodec.encode(event),
                now));
    }
}
