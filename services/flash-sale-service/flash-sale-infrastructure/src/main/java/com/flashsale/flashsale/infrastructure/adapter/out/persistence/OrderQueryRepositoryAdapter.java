package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import com.flashsale.flashsale.application.dto.OrderStatusView;
import com.flashsale.flashsale.application.port.out.OrderQueryPort;
import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.flashsale.domain.model.OrderStatus;
import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class OrderQueryRepositoryAdapter implements OrderQueryPort {

    private final FlashSaleOrderJpaRepository flashSaleOrderJpaRepository;
    private final FlashSaleProductJpaRepository flashSaleProductJpaRepository;

    public OrderQueryRepositoryAdapter(
            FlashSaleOrderJpaRepository flashSaleOrderJpaRepository,
            FlashSaleProductJpaRepository flashSaleProductJpaRepository) {
        this.flashSaleOrderJpaRepository = flashSaleOrderJpaRepository;
        this.flashSaleProductJpaRepository = flashSaleProductJpaRepository;
    }

    @Override
    public Optional<OrderStatusView> findByIdAndUser(OrderId orderId, UserId userId) {
        return flashSaleOrderJpaRepository.findById(orderId.value())
                .filter(order -> order.getUserId().equals(userId.value()))
                .flatMap(this::toView);
    }

    private Optional<OrderStatusView> toView(FlashSaleOrderJpaEntity order) {
        return flashSaleProductJpaRepository.findById(order.getFlashSaleProductId())
                .map(product -> new OrderStatusView(
                        new OrderId(order.getId()),
                        ProductId.of(product.getProductId()),
                        OrderStatus.valueOf(order.getStatus()),
                        order.getTotalAmount(),
                        order.getCreatedAt()));
    }
}
