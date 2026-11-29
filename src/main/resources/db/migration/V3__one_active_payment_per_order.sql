CREATE UNIQUE INDEX uq_payments_order_active ON payments (order_id) WHERE status IN ('PENDING', 'PAID');
