CREATE TABLE notifications(id uuid PRIMARY KEY,user_id uuid NOT NULL,order_id uuid NOT NULL,message text NOT NULL,created_at timestamptz DEFAULT now(),read boolean NOT NULL DEFAULT false);
CREATE INDEX notifications_user_idx ON notifications(user_id,created_at DESC);
