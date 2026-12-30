-- Existing orders created before V3 are preserved; their missing digest cannot authorize a retry.
ALTER TABLE orders ADD COLUMN request_fingerprint varchar(64);
ALTER TABLE orders ADD CONSTRAINT checkout_fingerprint_format
    CHECK (request_fingerprint IS NULL OR request_fingerprint ~ '^[0-9a-f]{64}$');
