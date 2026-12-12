import { NavLink, Outlet } from "react-router-dom";

const links = [
  ["Tổng quan", "/admin"],
  ["Loại sản phẩm", "/admin/categories"],
  ["Thương hiệu", "/admin/brands"],
  ["Sản phẩm", "/admin/products"],
  ["Ảnh sản phẩm", "/admin/product-images"],
  ["Đơn hàng", "/admin/orders"],
];

export default function AdminLayout() {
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
          <span>Khu vực quản trị</span>
          <NavLink to="/products">Mở cửa hàng</NavLink>
        </header>
        <Outlet />
      </main>
    </div>
  );
}
