-- Only needed when Hibernate schema auto-update is disabled.
-- With the current development setting (spring.jpa.hibernate.ddl-auto=update),
-- Hibernate will add this column automatically.

ALTER TABLE product
    ADD COLUMN image_url VARCHAR(500) NULL;
