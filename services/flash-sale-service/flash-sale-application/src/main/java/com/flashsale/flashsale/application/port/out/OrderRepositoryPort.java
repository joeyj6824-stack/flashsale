package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.application.dto.CreateOrderCommand;

public interface OrderRepositoryPort {

    void save(CreateOrderCommand command);
}
