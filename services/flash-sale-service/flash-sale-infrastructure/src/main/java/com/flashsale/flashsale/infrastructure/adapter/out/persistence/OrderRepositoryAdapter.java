package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import com.flashsale.flashsale.application.dto.CreateOrderCommand;
import com.flashsale.flashsale.application.port.out.OrderRepositoryPort;
import com.flashsale.flashsale.domain.model.OrderStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OrderRepositoryAdapter implements OrderRepositoryPort {

    private final FlashSaleOrderJpaRepository flashSaleOrderJpaRepository;

    public OrderRepositoryAdapter(FlashSaleOrderJpaRepository flashSaleOrderJpaRepository) {
        this.flashSaleOrderJpaRepository = flashSaleOrderJpaRepository;
    }

    @Override
    public void save(CreateOrderCommand command) {
        flashSaleOrderJpaRepository.save(new FlashSaleOrderJpaEntity(
                command.orderId().value(),
                command.userId().value(),
                command.flashSaleProductId(),
                1,
                command.totalAmount(),
                command.orderDate(),
                OrderStatus.PENDING.name(),
                Instant.now()));
    }
}
