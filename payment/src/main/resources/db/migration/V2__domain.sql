CREATE TABLE payments(order_id uuid PRIMARY KEY,user_id uuid NOT NULL,amount numeric(12,2) NOT NULL,status varchar(20) NOT NULL,reference uuid NOT NULL,created_at timestamptz DEFAULT now());
