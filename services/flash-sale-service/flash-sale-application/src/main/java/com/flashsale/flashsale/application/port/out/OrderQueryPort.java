package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.application.dto.OrderStatusView;
import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.domain.model.UserId;

import java.util.Optional;

public interface OrderQueryPort {

    Optional<OrderStatusView> findByIdAndUser(OrderId orderId, UserId userId);
}
