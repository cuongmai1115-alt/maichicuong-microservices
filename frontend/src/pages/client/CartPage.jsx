import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useCart } from "../../context/CartContext.jsx";
import Cart from "../../components/Cart.jsx";
import { orderService } from "../../services/orderService.js";

function getErrorMessage(error) {
  const data = error.response?.data;
  if (data?.message) return data.message;
  if (data?.errors) return Object.values(data.errors).join("; ");
  return "Không thể tạo đơn hàng. Hãy kiểm tra kết nối đến các service.";
}

export default function CartPage() {
  const { items, clear } = useCart();
  const navigate = useNavigate();
  const [customerName, setCustomerName] = useState("");
  const [customerPhone, setCustomerPhone] = useState("");
  const [shippingAddress, setShippingAddress] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function handleCreateOrder(event) {
    event.preventDefault();
    if (items.length === 0) {
      setError("Vui lòng chọn sản phẩm trước khi đặt hàng.");
      return;
    }

    setLoading(true);
    setError("");
    try {
      const order = await orderService.create({
        customerName,
        customerPhone,
        shippingAddress,
        items: items.map((item) => ({
          productId: item.productId,
          quantity: Number(item.quantity),
        })),
      });
      clear();
      navigate("/order-success", { state: { order } });
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-shell cart-page">
      <div className="section-heading">
        <div>
          <span className="eyebrow">THANH TOÁN</span>
          <h1>Thông tin đặt hàng</h1>
          <p>Order Service sẽ lấy lại tên và giá từng sản phẩm từ Product Service.</p>
        </div>
        <Link className="text-link" to="/products">← Tiếp tục mua sắm</Link>
      </div>

      <div className="checkout-layout">
        <form className="checkout-form panel" onSubmit={handleCreateOrder}>
          <h2>Thông tin khách hàng</h2>
          <label>
            Họ và tên
            <input value={customerName} onChange={(event) => setCustomerName(event.target.value)} maxLength={150} required />
          </label>
          <label>
            Số điện thoại
            <input value={customerPhone} onChange={(event) => setCustomerPhone(event.target.value)} maxLength={20} required />
          </label>
          <label>
            Địa chỉ giao hàng
            <textarea value={shippingAddress} onChange={(event) => setShippingAddress(event.target.value)} maxLength={500} rows={3} required />
          </label>
          {error && <div className="notice notice-error" role="alert">{error}</div>}
          <button className="button button-success button-block" disabled={loading || items.length === 0}>
            {loading ? "Đang tạo đơn hàng…" : "Đặt hàng"}
          </button>
        </form>
        <Cart />
      </div>
    </section>
  );
}
