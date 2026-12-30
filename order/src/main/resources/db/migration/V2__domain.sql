CREATE TABLE orders(id uuid PRIMARY KEY,user_id uuid NOT NULL,idempotency_key varchar(100) NOT NULL,status varchar(30) NOT NULL,total numeric(12,2) NOT NULL,address text NOT NULL,created_at timestamptz DEFAULT now(),updated_at timestamptz DEFAULT now(),UNIQUE(user_id,idempotency_key));
CREATE TABLE order_lines(order_id uuid NOT NULL REFERENCES orders(id),product_id uuid NOT NULL,name text NOT NULL,quantity int NOT NULL CHECK(quantity>0),price numeric(12,2) NOT NULL,PRIMARY KEY(order_id,product_id));
CREATE INDEX orders_user_created_idx ON orders(user_id,created_at DESC);
CREATE INDEX orders_status_created_idx ON orders(status,created_at DESC);
