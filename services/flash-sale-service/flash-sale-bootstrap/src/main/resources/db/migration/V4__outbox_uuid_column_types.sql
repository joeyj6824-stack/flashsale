ALTER TABLE purchase_outbox
    MODIFY purchase_id UUID NOT NULL,
    MODIFY item_id UUID NOT NULL;

ALTER TABLE processed_events
    MODIFY purchase_id UUID NOT NULL,
    MODIFY item_id UUID NOT NULL,
    MODIFY user_id UUID NOT NULL;
