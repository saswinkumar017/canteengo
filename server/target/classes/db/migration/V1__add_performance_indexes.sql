-- CanteenGo Database Index Migration
-- Purpose: Eliminate full-table scans on frequently queried columns
-- Apply: Run against production PostgreSQL database

-- ============================================================
-- ORDERS TABLE INDEXES
-- ============================================================

-- Composite index for canteen-level order listing (most common query)
CREATE INDEX IF NOT EXISTS idx_orders_canteen_created 
ON orders(canteen_id, created_at DESC);

-- Foodcourt-level order queries (POS kitchen display)
CREATE INDEX IF NOT EXISTS idx_orders_foodcourt_status_created 
ON orders(foodcourt_id, order_status, created_at ASC);

-- User order history
CREATE INDEX IF NOT EXISTS idx_orders_user_created 
ON orders(user_id, created_at DESC);

-- Short ID lookup (QR scanning, order verification)
CREATE INDEX IF NOT EXISTS idx_orders_short_id_foodcourt 
ON orders(short_id, foodcourt_id);

-- Date range queries for revenue reports
CREATE INDEX IF NOT EXISTS idx_orders_canteen_date_payment 
ON orders(canteen_id, created_at, payment_status);

-- Payment status filtering
CREATE INDEX IF NOT EXISTS idx_orders_payment_status 
ON orders(payment_status);

-- ============================================================
-- ORDER ITEMS TABLE INDEXES
-- ============================================================

-- Order items lookup (N+1 elimination support)
CREATE INDEX IF NOT EXISTS idx_order_items_order_id 
ON order_items(order_id);

-- Food-level analytics
CREATE INDEX IF NOT EXISTS idx_order_items_food_id 
ON order_items(food_id);

-- ============================================================
-- PAYMENTS TABLE INDEXES
-- ============================================================

-- Payment lookup by order
CREATE INDEX IF NOT EXISTS idx_payments_order_id 
ON payments(order_id);

-- Razorpay reconciliation
CREATE INDEX IF NOT EXISTS idx_payments_razorpay_order_id 
ON payments(razorpay_order_id);

CREATE INDEX IF NOT EXISTS idx_payments_razorpay_payment_id 
ON payments(razorpay_payment_id);

-- Canteen payment reports
CREATE INDEX IF NOT EXISTS idx_payments_canteen_status_date 
ON payments(order_id, payment_status, paid_at);

-- ============================================================
-- QR TOKENS TABLE INDEXES
-- ============================================================

-- QR validation (active tokens only)
CREATE INDEX IF NOT EXISTS idx_qr_tokens_order_unused 
ON qr_tokens(order_id) WHERE is_used = false;

-- Token lookup
CREATE INDEX IF NOT EXISTS idx_qr_tokens_token 
ON qr_tokens(token);

-- ============================================================
-- BILLS TABLE INDEXES
-- ============================================================

-- Bill lookup by order
CREATE INDEX IF NOT EXISTS idx_bills_order_id 
ON bills(order_id);

-- Bill number lookup
CREATE INDEX IF NOT EXISTS idx_bills_bill_number 
ON bills(bill_number);

-- ============================================================
-- REFRESH TOKENS TABLE INDEXES
-- ============================================================

-- Token lookup (login flow)
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_token 
ON refresh_tokens(token);

-- User active sessions
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_active 
ON refresh_tokens(user_id, is_revoked) WHERE is_revoked = false;

-- ============================================================
-- USERS TABLE INDEXES
-- ============================================================

-- Email uniqueness and lookup
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email 
ON users(email) WHERE email IS NOT NULL;

-- Phone lookup
CREATE INDEX IF NOT EXISTS idx_users_phone 
ON users(phone) WHERE phone IS NOT NULL;

-- Active users by college
CREATE INDEX IF NOT EXISTS idx_users_college_active 
ON users(college_id, is_active);

-- ============================================================
-- FOOD TABLE INDEXES
-- ============================================================

-- Available food items (menu queries)
CREATE INDEX IF NOT EXISTS idx_food_category_available 
ON foods(category_id, is_available);

-- Stock tracking
CREATE INDEX IF NOT EXISTS idx_food_canteen_available 
ON foods(canteen_id, is_available);

-- ============================================================
-- CATEGORIES TABLE INDEXES
-- ============================================================

-- Active categories by canteen/foodcourt
CREATE INDEX IF NOT EXISTS idx_categories_canteen_active 
ON categories(canteen_id, is_active);

CREATE INDEX IF NOT EXISTS idx_categories_foodcourt_active 
ON categories(foodcourt_id, is_active);

-- ============================================================
-- PRINTERS TABLE INDEXES
-- ============================================================

-- Active printers by foodcourt
CREATE INDEX IF NOT EXISTS idx_printers_foodcourt_active 
ON printers(foodcourt_id, is_active);

-- ============================================================
-- PRINT JOBS TABLE INDEXES
-- ============================================================

-- Job status tracking
CREATE INDEX IF NOT EXISTS idx_print_jobs_bill_status 
ON print_jobs(bill_id, status);
