package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.application.dto.PurchaseEvent;

public interface PurchaseEventPort {

    void publish(PurchaseEvent event);
}
