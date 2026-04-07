-- V2__add_concurrency_constraints.sql
-- Fixes for atomic QR consumption, payment idempotency, and stock integrity

-- 1. QR Token: composite index for atomic used check
CREATE INDEX IF NOT EXISTS idx_qr_token_id_used ON qr_tokens (id, is_used);

-- 2. Payment: unique constraint on razorpay_payment_id for idempotency
-- Already has @Column(unique = true) on entity, but ensure it exists
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uk_payment_razorpay_payment_id'
    ) THEN
        ALTER TABLE payments ADD CONSTRAINT uk_payment_razorpay_payment_id UNIQUE (razorpay_payment_id);
    END IF;
END $$;

-- 3. Payment: unique constraint on order_id (already exists via JPA unique=true, ensure it)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uk_payment_order_id'
    ) THEN
        ALTER TABLE payments ADD CONSTRAINT uk_payment_order_id UNIQUE (order_id);
    END IF;
END $$;

-- 4. QR Token: unique constraint on order_id (already exists via JPA unique=true)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uk_qr_token_order_id'
    ) THEN
        ALTER TABLE qr_tokens ADD CONSTRAINT uk_qr_token_order_id UNIQUE (order_id);
    END IF;
END $$;

-- 5. Payment: index on razorpay_payment_id for fast idempotency lookup
CREATE INDEX IF NOT EXISTS idx_payment_razorpay_payment_id ON payments (razorpay_payment_id);

-- 6. Order: index on foodcourt_id for scope-based queries
CREATE INDEX IF NOT EXISTS idx_order_foodcourt_id ON orders (foodcourt_id);

-- 7. Order: index on user_id for customer order lookups
CREATE INDEX IF NOT EXISTS idx_order_user_id ON orders (user_id);

-- 8. Order: index on payment_status for payment verification queries
CREATE INDEX IF NOT EXISTS idx_order_payment_status ON orders (payment_status);

-- 9. Order: composite index for canteen + created_at (pagination)
CREATE INDEX IF NOT EXISTS idx_order_canteen_created ON orders (canteen_id, created_at DESC);

-- 10. Order Item: index on order_id (already exists, ensure it)
CREATE INDEX IF NOT EXISTS idx_order_item_order_id ON order_items (order_id);

-- 11. Food: index on is_available for menu queries
CREATE INDEX IF NOT EXISTS idx_food_available ON foods (canteen_id, is_available);

-- 12. Bill: index on order_id for bill lookups
CREATE INDEX IF NOT EXISTS idx_bill_order_id ON bills (order_id);
