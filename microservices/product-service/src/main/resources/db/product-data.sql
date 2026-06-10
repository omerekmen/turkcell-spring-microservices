-- Mock catalog seeded on every startup (spring.sql.init). ON CONFLICT keeps it idempotent.
-- Product p5 (Cookbook) intentionally has 0 stock to exercise the StockRejected path.

INSERT INTO categories (id, name) VALUES
    ('c0000000-0000-0000-0000-000000000001', 'Electronics'),
    ('c0000000-0000-0000-0000-000000000002', 'Books')
ON CONFLICT (id) DO NOTHING;

INSERT INTO products (id, category_id, name, price) VALUES
    ('a0000000-0000-0000-0000-000000000001', 'c0000000-0000-0000-0000-000000000001', 'Laptop',      1500.00),
    ('a0000000-0000-0000-0000-000000000002', 'c0000000-0000-0000-0000-000000000001', 'Phone',        800.00),
    ('a0000000-0000-0000-0000-000000000003', 'c0000000-0000-0000-0000-000000000001', 'Headphones',   120.00),
    ('a0000000-0000-0000-0000-000000000004', 'c0000000-0000-0000-0000-000000000002', 'Novel',         25.00),
    ('a0000000-0000-0000-0000-000000000005', 'c0000000-0000-0000-0000-000000000002', 'Cookbook',      40.00)
ON CONFLICT (id) DO NOTHING;

INSERT INTO stocks (product_id, available_quantity, reserved_quantity, version) VALUES
    ('a0000000-0000-0000-0000-000000000001', 10,  0, 0),
    ('a0000000-0000-0000-0000-000000000002', 25,  0, 0),
    ('a0000000-0000-0000-0000-000000000003', 100, 0, 0),
    ('a0000000-0000-0000-0000-000000000004', 50,  0, 0),
    ('a0000000-0000-0000-0000-000000000005', 0,   0, 0)
ON CONFLICT (product_id) DO NOTHING;
