import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { customerService } from "../../services/customerService.js";
import { orderService } from "../../services/orderService.js";
import { paymentService } from "../../services/paymentService.js";
import { productService } from "../../services/productService.js";

const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

const sections = [
  ["Loại sản phẩm", "/admin/categories"],
  ["Thương hiệu", "/admin/brands"],
  ["Sản phẩm", "/admin/products"],
  ["Ảnh sản phẩm", "/admin/product-images"],
  ["Khách hàng", "/admin/customers"],
  ["Kho hàng", "/admin/inventory"],
  ["Đơn hàng", "/admin/orders"],
  ["Thanh toán", "/admin/payments"],
];

async function getPaidRevenue() {
  let page = 0;
  let total = 0;
  let result;
  do {
    result = await paymentService.search({ status: "PAID", page, size: 100 });
    for (const payment of result.content) total += Number(payment.amount);
    page += 1;
  } while (page < result.totalPages);
  return money.format(total);
}

export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    let active = true;
    Promise.allSettled([
      productService.getAll().then((rows) => rows.length),
      customerService.search({ size: 1 }).then((data) => data.totalElements),
      orderService.getAll().then((rows) => rows.length),
      getPaidRevenue(),
    ]).then((results) => {
      if (active) setStats(results);
    });
    return () => { active = false; };
  }, [reload]);

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <h1>Tổng quan bán hàng</h1>
        <button type="button" className="table-action" disabled={!stats} onClick={() => {
          setStats(null);
          setReload((value) => value + 1);
        }}>Làm mới</button>
      </div>

      {!stats && <p className="muted" role="status">Đang tải số liệu…</p>}
      {stats?.some((result) => result.status === "rejected") && (
        <p className="notice notice-error" role="alert">Một số số liệu chưa tải được. Bạn có thể thử lại bằng nút Làm mới.</p>
      )}

      <div className="stats-grid">
        {["Sản phẩm", "Khách hàng", "Đơn hàng", "Doanh thu đã thu"].map((label, index) => (
          <div className="panel stat-card" key={label}>
            <span className="muted">{label}</span>
            <strong>{stats?.[index]?.value ?? "—"}</strong>
          </div>
        ))}
      </div>

      <div className="admin-cards">
        {sections.map(([title, path]) => (
          <Link className="admin-card" to={path} key={path}>
            <strong>{title}</strong>
          </Link>
        ))}
      </div>
    </section>
  );
}
