import { Link, NavLink, Outlet } from "react-router-dom";
import { useCurrentUser } from "../services/authService.js";

const links = [
  ["Tổng quan", "/admin"],
  ["Loại sản phẩm", "/admin/categories"],
  ["Thương hiệu", "/admin/brands"],
  ["Sản phẩm", "/admin/products"],
  ["Ảnh sản phẩm", "/admin/product-images"],
  ["Khách hàng", "/admin/customers"],
  ["Kho hàng", "/admin/inventory"],
  ["Đơn hàng", "/admin/orders"],
  ["Thanh toán", "/admin/payments"],
];

export default function AdminLayout() {
  const user = useCurrentUser();

  const hasAdminRole = user?.role === "Admin";

  return (
    <div className="admin-frame">
      <aside className="admin-sidebar">
        <NavLink className="admin-brand" to="/admin">ShopOnline <span>Admin</span></NavLink>
        <nav aria-label="Điều hướng quản trị">
          {links.map(([label, path]) => (
            <NavLink key={path} to={path} end={path === "/admin"}>
              {label}
            </NavLink>
          ))}
        </nav>
      </aside>
      <main className="admin-main">
        <header className="admin-topbar">
          <span>
            Khu vực quản trị · <strong>{user.fullName}</strong> ({user.role})
          </span>
          <div className="admin-row-actions">
            <Link to="/login">Đổi tài khoản</Link>
            <NavLink to="/products">Mở cửa hàng</NavLink>
          </div>
        </header>
        {hasAdminRole ? (
          <Outlet />
        ) : (
          <section className="admin-content">
            <div className="panel empty-state">
              <h1>Bạn đang đăng nhập với vai trò {user.role}</h1>
              <p className="muted">Chọn tài khoản mẫu Admin để sử dụng khu vực quản trị.</p>
              <div className="form-inline-actions" style={{ justifyContent: "center", marginTop: 12 }}>
                <Link className="button button-primary" to="/login">Đổi tài khoản</Link>
                <Link className="button" to="/products">Về trang cửa hàng</Link>
              </div>
            </div>
          </section>
        )}
      </main>
    </div>
  );
}
