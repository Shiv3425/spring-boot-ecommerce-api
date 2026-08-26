-- DEVELOPMENT ONLY. Deletes all order/payment test data but keeps users/products/carts.
DELETE FROM order_items;
DELETE FROM orders;
ALTER TABLE order_items AUTO_INCREMENT = 1;
ALTER TABLE orders AUTO_INCREMENT = 1;
