import { Route, Routes } from "react-router-dom";
import AdminLayout from "../layouts/AdminLayout.jsx";
import ClientLayout from "../layouts/ClientLayout.jsx";
import CustomerManagementPage from "../pages/admin/CustomerManagementPage.jsx";
import AdminDashboardPage from "../pages/admin/AdminDashboardPage.jsx";
import InventoryManagementPage from "../pages/admin/InventoryManagementPage.jsx";
import OrderManagementPage from "../pages/admin/OrderManagementPage.jsx";
import PaymentManagementPage from "../pages/admin/PaymentManagementPage.jsx";
import ProductImageManagementPage from "../pages/admin/ProductImageManagementPage.jsx";
import ProductManagementPage from "../pages/admin/ProductManagementPage.jsx";
import ReferenceDataPage from "../pages/admin/ReferenceDataPage.jsx";
import CartPage from "../pages/client/CartPage.jsx";
import HomePage from "../pages/client/HomePage.jsx";
import LoginPage from "../pages/client/LoginPage.jsx";
import MyOrdersPage from "../pages/client/MyOrdersPage.jsx";
import OrderSuccessPage from "../pages/client/OrderSuccessPage.jsx";
import ProductDetailPage from "../pages/client/ProductDetailPage.jsx";
import ProductListPage from "../pages/client/ProductListPage.jsx";
import { brandService } from "../services/brandService.js";
import { categoryService } from "../services/categoryService.js";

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
        <Route path="orders" element={<MyOrdersPage />} />
        <Route path="login" element={<LoginPage />} />
      </Route>
      <Route path="/admin" element={<AdminLayout />}>
        <Route index element={<AdminDashboardPage />} />
        <Route path="categories" element={<ReferenceDataPage title="Loại sản phẩm" resource={categoryService} />} />
        <Route path="brands" element={<ReferenceDataPage title="Thương hiệu" resource={brandService} />} />
        <Route path="products" element={<ProductManagementPage />} />
        <Route path="product-images" element={<ProductImageManagementPage />} />
        <Route path="customers" element={<CustomerManagementPage />} />
        <Route path="inventory" element={<InventoryManagementPage />} />
        <Route path="orders" element={<OrderManagementPage />} />
        <Route path="payments" element={<PaymentManagementPage />} />
      </Route>
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
