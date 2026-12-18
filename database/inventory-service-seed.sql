-- Du lieu mau cho Inventory Service (MySQL, database inventory_db).
-- Chay sau khi Inventory Service da khoi dong lan dau (Hibernate tao bang inventory, inventory_transactions).
-- Script co the chay lai: product_id da ton tai se duoc bo qua.

USE inventory_db;
START TRANSACTION;

INSERT INTO inventory (product_id, stock_quantity, reserved_quantity, updated_at)
SELECT s.product_id, s.stock_quantity, 0, NOW()
FROM (
    SELECT 1 AS product_id, 50 AS stock_quantity
    UNION ALL SELECT 2, 30
    UNION ALL SELECT 3, 20
    UNION ALL SELECT 4, 15
    UNION ALL SELECT 5, 4
) AS s
WHERE NOT EXISTS (SELECT 1 FROM inventory i WHERE i.product_id = s.product_id);

COMMIT;
