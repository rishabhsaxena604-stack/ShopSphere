-- Disposable benchmark database only. Deterministic synthetic products, no fabricated sales.
INSERT INTO products(id,name,category,description,price,image,active)
SELECT md5('benchmark-product-'||i)::uuid,
       (ARRAY['Studio','Canvas','Classic','Camera','Cotton','Everyday'])[1+(i%6)]||' Bench '||i,
       (ARRAY['Electronics','Accessories','Fashion','Home'])[1+(i%4)],
       'Synthetic catalog record for search benchmark '||i,
       99+(i%20000),
       '/images/photo-1505740420928-5e560c06d30e.jpg', true
FROM generate_series(1,10000) i ON CONFLICT(id) DO NOTHING;
ANALYZE products;
