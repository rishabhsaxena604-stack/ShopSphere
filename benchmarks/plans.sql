-- Run in disposable catalog or order database; ANALYZE after seeding representative data.
ANALYZE products;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM products WHERE active AND category='Electronics' ORDER BY price,id LIMIT 12;
-- In order database:
-- ANALYZE orders;
-- EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM orders WHERE user_id='00000000-0000-0000-0000-000000000000' ORDER BY created_at DESC LIMIT 20;
