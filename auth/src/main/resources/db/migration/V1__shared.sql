CREATE TABLE outbox (id uuid PRIMARY KEY, aggregate_id uuid NOT NULL, payload text NOT NULL, created_at timestamptz NOT NULL DEFAULT now(), published_at timestamptz);
CREATE INDEX outbox_pending_idx ON outbox(created_at) WHERE published_at IS NULL;
CREATE TABLE processed_event (id uuid PRIMARY KEY, processed_at timestamptz NOT NULL DEFAULT now());
