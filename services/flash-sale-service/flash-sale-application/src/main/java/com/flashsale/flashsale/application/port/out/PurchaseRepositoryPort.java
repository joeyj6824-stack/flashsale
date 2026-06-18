package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.application.dto.CreateOrderCommand;
import com.flashsale.flashsale.application.dto.OrderCreatedEvent;

public interface PurchaseRepositoryPort {

    void saveOrderAndOutbox(CreateOrderCommand command, OrderCreatedEvent event);
}
