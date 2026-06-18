INSERT INTO products (id, name, sku, global_quantity)
VALUES
    ('11111111-1111-1111-1111-111111111101', 'Flash Phone', 'PHONE-001', 1000),
    ('11111111-1111-1111-1111-111111111102', 'Flash Earbuds', 'AUDIO-001', 1000);

INSERT INTO flash_sales (id, name, start_time, end_time)
VALUES (
    '22222222-2222-2222-2222-222222222201',
    'Morning Flash Sale',
    DATE_SUB(NOW(), INTERVAL 1 DAY),
    DATE_ADD(NOW(), INTERVAL 1 DAY)
);

INSERT INTO flash_sale_products (id, flash_sale_id, product_id, sale_price, original_quantity, available_quantity)
VALUES
    ('33333333-3333-3333-3333-333333333301', '22222222-2222-2222-2222-222222222201', '11111111-1111-1111-1111-111111111101', 99.99, 50, 50),
    ('33333333-3333-3333-3333-333333333302', '22222222-2222-2222-2222-222222222201', '11111111-1111-1111-1111-111111111102', 19.99, 100, 100);

INSERT INTO user_balances (user_id, balance, currency)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 500.00, 'VND'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 10.00, 'VND');
