-- Du lieu mau cho Customer Service (MySQL, database customer_db).
-- Chay sau khi Customer Service da khoi dong lan dau (Hibernate tao bang customers, addresses).
-- Script co the chay lai: khach hang da ton tai (theo so dien thoai) se duoc bo qua.

USE customer_db;
START TRANSACTION;

INSERT INTO customers (full_name, phone, email, active, created_at)
SELECT s.full_name, s.phone, s.email, s.active, NOW()
FROM (
    SELECT 'Nguyễn Văn An' AS full_name, '0901234561' AS phone, 'an.nguyen@gmail.com' AS email, TRUE AS active
    UNION ALL SELECT 'Trần Thị Bình', '0901234562', 'binh.tran@gmail.com', TRUE
    UNION ALL SELECT 'Lê Hoàng Cường', '0901234563', 'cuong.le@gmail.com', TRUE
    UNION ALL SELECT 'Phạm Minh Dũng', '0901234564', NULL, TRUE
    UNION ALL SELECT 'Võ Thị Em', '0901234565', 'em.vo@gmail.com', FALSE
) AS s
WHERE NOT EXISTS (SELECT 1 FROM customers c WHERE c.phone = s.phone);

INSERT INTO addresses (customer_id, receiver_name, receiver_phone, address_line, is_default)
SELECT c.id, s.receiver_name, s.receiver_phone, s.address_line, s.is_default
FROM (
    SELECT '0901234561' AS phone, 'Nguyễn Văn An' AS receiver_name, '0901234561' AS receiver_phone,
           '12 Nguyễn Văn Bảo, Phường 4, Gò Vấp, TP.HCM' AS address_line, TRUE AS is_default
    UNION ALL SELECT '0901234561', 'Nguyễn Văn An', '0901234561', '45 Lê Lợi, Bến Nghé, Quận 1, TP.HCM', FALSE
    UNION ALL SELECT '0901234562', 'Trần Thị Bình', '0901234562', '88 Cách Mạng Tháng 8, Quận 3, TP.HCM', TRUE
    UNION ALL SELECT '0901234563', 'Lê Hoàng Cường', '0901234563', '140 Lê Trọng Tấn, Tân Phú, TP.HCM', TRUE
    UNION ALL SELECT '0901234564', 'Phạm Minh Dũng', '0901234564', '25 Võ Văn Ngân, Thủ Đức, TP.HCM', TRUE
) AS s
JOIN customers c ON c.phone = s.phone
WHERE NOT EXISTS (
    SELECT 1 FROM addresses a WHERE a.customer_id = c.id AND a.address_line = s.address_line
);

COMMIT;
