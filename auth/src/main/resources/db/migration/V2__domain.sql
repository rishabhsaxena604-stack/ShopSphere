CREATE TABLE users(id uuid PRIMARY KEY,email varchar(254) UNIQUE NOT NULL,password_hash text NOT NULL,name varchar(100) NOT NULL,role varchar(20) NOT NULL CHECK(role IN ('CUSTOMER','ADMIN')),created_at timestamptz DEFAULT now());
CREATE TABLE refresh_tokens(token_hash text PRIMARY KEY,user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,expires_at timestamptz NOT NULL);
CREATE TABLE addresses(id uuid PRIMARY KEY,user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,label text NOT NULL,line text NOT NULL,city text NOT NULL,postal_code text NOT NULL);
CREATE INDEX addresses_user_idx ON addresses(user_id);
