# Quản lý bán hàng

Sinh viên thực hiện **Mai Chí Cường**, MSSV **2124110113**.

Đồ án môn Lập trình Web 3 – Spring Boot & Microservices, Lab 05.

## Các dịch vụ

| Dịch vụ | Cổng | Database | Hệ quản trị |
| --- | --- | --- | --- |
| product-service | 8081 | product_db | MySQL/MariaDB |
| order-service | 8082 | order_db | SQL Server |
| customer-service | 8083 | customer_db | MySQL/MariaDB |
| inventory-service | 8084 | inventory_db | MySQL/MariaDB |
| payment-service | 8085 | payment_db | SQL Server |
| Frontend React | 5173 | — | — |

## Công nghệ

Java 21, Spring Boot, Spring Data JPA, Jakarta Validation, RestClient, RabbitMQ, React, Vite và Axios.

## Chức năng và quy trình

- Quản lý danh mục, thương hiệu, sản phẩm và ảnh sản phẩm.
- Quản lý khách hàng và địa chỉ nhận hàng.
- Nhập, xuất và theo dõi tồn kho.
- Giỏ hàng, đặt hàng, theo dõi và xử lý đơn hàng.
- Thanh toán chuyển khoản mô phỏng và thu tiền khi giao hàng (COD).
- Đặt hàng, kiểm tra giá và tồn, giữ hàng qua RabbitMQ, xử lý đơn, xác nhận thanh toán, xuất kho và hoàn thành.
- Hủy đơn trước khi hoàn thành, giải phóng hàng đang giữ và hoàn tiền mô phỏng.
- Tài khoản giả lập Admin và Client, cảnh báo tồn kho thấp và tổng hợp đơn chờ xử lý.

## Chạy ứng dụng

Khởi động MySQL/MariaDB, SQL Server và RabbitMQ. Điền thông tin kết nối vào `.env` của từng service theo `.env.example`.

Trong mỗi thư mục `backend/<tên-service>`, chạy `mvnw.cmd spring-boot:run` trên Windows.

Trong thư mục `frontend`, chạy `npm install` rồi `npm run dev`. Chạy `npm run build:readable` để xuất bản build dễ đọc.

## Tài liệu và kiểm thử

- [Phân tích và thiết kế hệ thống V2](docs/4_MaiChiCuong_2124110113_V2.docx).
- Dữ liệu mẫu nằm trong thư mục `database`.
- Đã kiểm thử CRUD, luồng bán hàng qua Chrome, RestClient và RabbitMQ trên các database riêng của MariaDB và SQL Server.
- Database cũ `product_db` trên máy phát triển còn lỗi MariaDB 1932 khi đọc bảng sản phẩm. Cần khắc phục để chạy trên dữ liệu cũ.
- Email, chuyển khoản và hoàn tiền đang được mô phỏng phục vụ thực hành.

Các tệp `.env`, `target`, `node_modules`, `dist` và log được loại khỏi Git bằng `.gitignore`.
