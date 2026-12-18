-- Du lieu mau cho Payment Service (SQL Server, database payment_db).
-- Buoc 1: chay phan TAO DATABASE truoc khi khoi dong Payment Service lan dau.
-- Buoc 2: khoi dong Payment Service (Hibernate tao bang payments), roi chay phan DU LIEU MAU.
-- order_id lay theo ma don trong order_db, sua lai cho khop voi du lieu cua ban neu can.

-- ===== Buoc 1: tao database =====
IF DB_ID('payment_db') IS NULL
    CREATE DATABASE payment_db;
GO

-- ===== Buoc 2: du lieu mau (chay sau khi service da tao bang) =====
USE payment_db;
GO

INSERT INTO payments (order_id, amount, method, status, transaction_code, note, created_at, paid_at, refunded_at)
SELECT s.order_id, s.amount, s.method, s.status, s.transaction_code, s.note, SYSDATETIME(), s.paid_at, s.refunded_at
FROM (VALUES
    (10014, 32500.25, 'COD',           'PENDING',  'PAY202612120001', N'Thu tiền khi giao hàng',        NULL,          NULL),
    (10015, 32500.25, 'BANK_TRANSFER', 'PAID',     'PAY202612120002', N'Chuyển khoản qua ngân hàng',    SYSDATETIME(), NULL),
    (10016, 32500.25, 'BANK_TRANSFER', 'REFUNDED', 'PAY202612120003', N'Hoàn tiền do khách hủy đơn',    SYSDATETIME(), SYSDATETIME()),
    (10017, 32500.25, 'COD',           'FAILED',   'PAY202612120004', N'Khách không nhận hàng',         NULL,          NULL)
) AS s (order_id, amount, method, status, transaction_code, note, paid_at, refunded_at)
WHERE NOT EXISTS (SELECT 1 FROM payments p WHERE p.transaction_code = s.transaction_code);
GO
