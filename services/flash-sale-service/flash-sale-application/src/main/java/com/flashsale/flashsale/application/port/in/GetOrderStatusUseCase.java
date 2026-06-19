package com.flashsale.flashsale.application.port.in;

import com.flashsale.application.common.Result;
import com.flashsale.flashsale.application.dto.OrderStatusView;
import com.flashsale.flashsale.application.error.PurchaseError;
import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.domain.model.UserId;

public interface GetOrderStatusUseCase {

    Result<OrderStatusView, PurchaseError> getOrderStatus(UserId userId, OrderId orderId);
}
