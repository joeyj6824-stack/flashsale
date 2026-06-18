package com.flashsale.flashsale.infrastructure.adapter.out.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedEventCodec {

    private final ObjectMapper objectMapper;

    public OrderCreatedEventCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String encode(OrderCreatedEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("failed to encode order.created event", exception);
        }
    }

    public OrderCreatedEvent decode(String payload) {
        try {
            return objectMapper.readValue(payload, OrderCreatedEvent.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("failed to decode order.created event", exception);
        }
    }
}
