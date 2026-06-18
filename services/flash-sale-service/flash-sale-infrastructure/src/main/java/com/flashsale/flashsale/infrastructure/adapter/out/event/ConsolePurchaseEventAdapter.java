package com.flashsale.flashsale.infrastructure.adapter.out.event;

import com.flashsale.flashsale.application.dto.PurchaseEvent;
import com.flashsale.flashsale.application.port.out.PurchaseEventPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ConsolePurchaseEventAdapter implements PurchaseEventPort {

    private static final Logger log = LoggerFactory.getLogger(ConsolePurchaseEventAdapter.class);

    @Override
    public void publish(PurchaseEvent event) {
        log.info(
                "PurchaseEvent slot={} product={} user={} date={}",
                event.slotId(),
                event.productId(),
                event.userId(),
                event.orderDate());
    }
}
