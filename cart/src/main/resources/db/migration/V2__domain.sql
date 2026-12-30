CREATE TABLE cart_items(user_id uuid NOT NULL, product_id uuid NOT NULL,quantity int NOT NULL CHECK(quantity BETWEEN 1 AND 99),PRIMARY KEY(user_id,product_id));
CREATE TABLE wishlist(user_id uuid NOT NULL,product_id uuid NOT NULL,PRIMARY KEY(user_id,product_id));
