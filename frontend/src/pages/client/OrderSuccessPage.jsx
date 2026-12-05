import { Link, useLocation } from "react-router-dom";

const formatPrice = (value) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(value || 0);

export default function OrderSuccessPage() {
  const { state } = useLocation();
  const order = state?.order;

  return (
    <section className="page-shell success-page">
      <div className="success-mark" aria-hidden="true">✓</div>
      <span className="eyebrow">ĐẶT HÀNG</span>
      <h1>{order ? "Đặt hàng thành công" : "Hoàn tất đơn hàng"}</h1>
      {order ? (
        <div className="success-summary">
          <p>Mã đơn hàng <strong>#{order.id}</strong></p>
          <p>Tổng thanh toán <strong>{formatPrice(Number(order.totalAmount))}</strong></p>
        </div>
      ) : (
        <p className="muted">Hãy tạo đơn hàng từ giỏ hàng để xem kết quả tại đây.</p>
      )}
      <Link className="button button-primary" to="/products">Tiếp tục mua sắm</Link>
    </section>
  );
}
