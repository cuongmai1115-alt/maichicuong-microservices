import { Link } from "react-router-dom";

const sections = [
  ["Loại sản phẩm", "/admin/categories", "categories"],
  ["Thương hiệu", "/admin/brands", "brands"],
  ["Sản phẩm", "/admin/products", "products"],
  ["Ảnh sản phẩm", "/admin/product-images", "product-images"],
  ["Đơn hàng", "/admin/orders", "orders"],
];

export default function DashboardPage() {
  return (
    <section className="admin-content">
      <span className="eyebrow">ADMIN</span>
      <h1>Tổng quan</h1>
      <p className="muted">Quản lý dữ liệu sản phẩm và theo dõi đơn hàng phát sinh từ cửa hàng.</p>
      <div className="admin-cards">
        {sections.map(([title, path, key]) => (
          <Link className="admin-card" to={path} key={key}>
            <span className="admin-card-icon">{title.slice(0, 1)}</span>
            <strong>{title}</strong>
            <span className="muted">Mở mục quản lý →</span>
          </Link>
        ))}
      </div>
    </section>
  );
}
