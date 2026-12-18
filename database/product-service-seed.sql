-- Du lieu mau cho Product Service (MySQL/MariaDB).
-- Chay sau khi Product Service da tao cac bang categories, brands, products, product_images.
-- Script co the chay lai: cac SKU, category, brand va image URL da ton tai se duoc bo qua.

USE product_db;
START TRANSACTION;

INSERT INTO categories (name, description)
SELECT s.name, s.description
FROM (
    SELECT 'Điện thoại' AS name, 'Điện thoại thông minh và điện thoại di động.' AS description
    UNION ALL SELECT 'Laptop', 'Máy tính xách tay phục vụ học tập và công việc.'
    UNION ALL SELECT 'Máy tính bảng', 'Máy tính bảng cho học tập và giải trí.'
    UNION ALL SELECT 'Phụ kiện', 'Phụ kiện điện tử và thiết bị kết nối.'
    UNION ALL SELECT 'Thiết bị gia dụng', 'Thiết bị điện tử sử dụng trong gia đình.'
) AS s
WHERE NOT EXISTS (SELECT 1 FROM categories c WHERE c.name = s.name);

INSERT INTO brands (name, description)
SELECT s.name, s.description
FROM (
    SELECT 'Samsung' AS name, 'Thương hiệu điện tử và thiết bị di động.' AS description
    UNION ALL SELECT 'Apple', 'Thương hiệu máy tính và thiết bị di động.'
    UNION ALL SELECT 'Xiaomi', 'Thương hiệu điện tử và thiết bị thông minh.'
    UNION ALL SELECT 'Lenovo', 'Thương hiệu máy tính và thiết bị công nghệ.'
    UNION ALL SELECT 'Anker', 'Thương hiệu phụ kiện và thiết bị sạc.'
) AS s
WHERE NOT EXISTS (SELECT 1 FROM brands b WHERE b.name = s.name);

INSERT INTO products (sku, name, description, price, quantity, category_id, brand_id)
SELECT s.sku, s.name, s.description, s.price, s.quantity, c.id, b.id
FROM (
    SELECT 'LAB03-P001' AS sku, 'Samsung Galaxy A55' AS name,
           'Điện thoại thông minh Samsung Galaxy A55.' AS description,
           8490000.00 AS price, 25 AS quantity, 'Điện thoại' AS category_name, 'Samsung' AS brand_name
    UNION ALL SELECT 'LAB03-P002', 'Apple iPhone 15', 'Điện thoại thông minh Apple iPhone 15.',
           18990000.00, 18, 'Điện thoại', 'Apple'
    UNION ALL SELECT 'LAB03-P003', 'Xiaomi Redmi Note 13', 'Điện thoại thông minh Xiaomi Redmi Note 13.',
           4990000.00, 32, 'Điện thoại', 'Xiaomi'
    UNION ALL SELECT 'LAB03-P004', 'Lenovo IdeaPad Slim 3', 'Laptop Lenovo dùng cho học tập và công việc.',
           12990000.00, 12, 'Laptop', 'Lenovo'
    UNION ALL SELECT 'LAB03-P005', 'Apple MacBook Air M2', 'Laptop Apple MacBook Air sử dụng chip M2.',
           24990000.00, 9, 'Laptop', 'Apple'
    UNION ALL SELECT 'LAB03-P006', 'Samsung Galaxy Tab S9 FE', 'Máy tính bảng Samsung Galaxy Tab S9 FE.',
           9990000.00, 14, 'Máy tính bảng', 'Samsung'
    UNION ALL SELECT 'LAB03-P007', 'Xiaomi Pad 6', 'Máy tính bảng Xiaomi Pad 6.',
           7990000.00, 16, 'Máy tính bảng', 'Xiaomi'
    UNION ALL SELECT 'LAB03-P008', 'Anker 323 Charger', 'Bộ sạc nhanh Anker 323.',
           590000.00, 40, 'Phụ kiện', 'Anker'
    UNION ALL SELECT 'LAB03-P009', 'Anker Soundcore Q20i', 'Tai nghe Bluetooth Anker Soundcore Q20i.',
           1290000.00, 22, 'Phụ kiện', 'Anker'
    UNION ALL SELECT 'LAB03-P010', 'Samsung Smart TV 43 inch', 'TV Samsung 43 inch dùng trong gia đình.',
           7990000.00, 8, 'Thiết bị gia dụng', 'Samsung'
) AS s
JOIN categories c ON c.name = s.category_name
JOIN brands b ON b.name = s.brand_name
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.sku = s.sku);

INSERT INTO product_images (product_id, image_url)
SELECT p.id, s.image_url
FROM (
    SELECT 'LAB03-P001' AS sku, 'https://placehold.co/600x600?text=Galaxy-A55' AS image_url
    UNION ALL SELECT 'LAB03-P002', 'https://placehold.co/600x600?text=iPhone-15'
    UNION ALL SELECT 'LAB03-P003', 'https://placehold.co/600x600?text=Redmi-Note-13'
    UNION ALL SELECT 'LAB03-P004', 'https://placehold.co/600x600?text=IdeaPad-Slim-3'
    UNION ALL SELECT 'LAB03-P005', 'https://placehold.co/600x600?text=MacBook-Air-M2'
    UNION ALL SELECT 'LAB03-P006', 'https://placehold.co/600x600?text=Galaxy-Tab-S9-FE'
    UNION ALL SELECT 'LAB03-P007', 'https://placehold.co/600x600?text=Xiaomi-Pad-6'
    UNION ALL SELECT 'LAB03-P008', 'https://placehold.co/600x600?text=Anker-323-Charger'
    UNION ALL SELECT 'LAB03-P009', 'https://placehold.co/600x600?text=Soundcore-Q20i'
    UNION ALL SELECT 'LAB03-P010', 'https://placehold.co/600x600?text=Samsung-TV-43'
) AS s
JOIN products p ON p.sku = s.sku
WHERE NOT EXISTS (
    SELECT 1 FROM product_images pi
    WHERE pi.product_id = p.id AND pi.image_url = s.image_url
);

COMMIT;
