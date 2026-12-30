-- PostgreSQL pg_trgm is supported by standard PostgreSQL and RDS PostgreSQL.
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX products_name_trgm_idx ON products USING gin(name gin_trgm_ops) WHERE active;
CREATE INDEX products_description_trgm_idx ON products USING gin(description gin_trgm_ops) WHERE active;
