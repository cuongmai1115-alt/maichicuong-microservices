import { Route, Routes } from "react-router-dom";
import AdminLayout from "../layouts/AdminLayout.jsx";
import ClientLayout from "../layouts/ClientLayout.jsx";
import AdminDashboardPage from "../pages/admin/DashboardPage.jsx";
import AdminPlaceholderPage from "../pages/admin/AdminPlaceholderPage.jsx";
import CartPage from "../pages/client/CartPage.jsx";
import HomePage from "../pages/client/HomePage.jsx";
import OrderSuccessPage from "../pages/client/OrderSuccessPage.jsx";
import ProductDetailPage from "../pages/client/ProductDetailPage.jsx";
import ProductListPage from "../pages/client/ProductListPage.jsx";

function NotFoundPage() {
  return (
    <section className="empty-state page-shell">
      <span className="eyebrow">404</span>
      <h1>Không tìm thấy trang</h1>
      <p>Đường dẫn này chưa được khai báo trong ứng dụng.</p>
    </section>
  );
}

export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<ClientLayout />}>
        <Route index element={<HomePage />} />
        <Route path="products" element={<ProductListPage />} />
        <Route path="products/:id" element={<ProductDetailPage />} />
        <Route path="cart" element={<CartPage />} />
        <Route path="order-success" element={<OrderSuccessPage />} />
      </Route>
      <Route path="/admin" element={<AdminLayout />}>
        <Route index element={<AdminDashboardPage />} />
        <Route path="categories" element={<AdminPlaceholderPage title="Quản lý loại sản phẩm" />} />
        <Route path="brands" element={<AdminPlaceholderPage title="Quản lý thương hiệu" />} />
        <Route path="products" element={<AdminPlaceholderPage title="Quản lý sản phẩm" />} />
        <Route path="orders" element={<AdminPlaceholderPage title="Quản lý đơn hàng" />} />
      </Route>
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
