import { Link } from "react-router-dom";
import { useCart } from "../context/CartContext.jsx";

const formatPrice = (value) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(value);

export default function Cart({ compact = false }) {
  const { items, total, setQuantity, remove } = useCart();

  if (items.length === 0) {
    return (
      <section className={`cart-panel ${compact ? "cart-panel-compact" : ""}`}>
        <h2>Giỏ hàng</h2>
        <p className="muted">Bạn chưa chọn sản phẩm nào.</p>
        <Link className="text-link" to="/products">Xem sản phẩm</Link>
      </section>
    );
  }

  return (
    <section className={`cart-panel ${compact ? "cart-panel-compact" : ""}`}>
      <div className="cart-panel-heading">
        <h2>Giỏ hàng</h2>
        <span className="count-pill">{items.reduce((sum, item) => sum + item.quantity, 0)}</span>
      </div>
      <div className="cart-items">
        {items.map((item) => (
          <div className="cart-item" key={item.productId}>
            <div className="cart-item-copy">
              <Link to={`/products/${item.productId}`}>{item.name}</Link>
              <strong>{formatPrice(item.price)}</strong>
            </div>
            <div className="cart-item-controls">
              <button aria-label={`Giảm ${item.name}`} disabled={item.quantity <= 1} onClick={() => setQuantity(item.productId, item.quantity - 1)}>−</button>
              <span>{item.quantity}</span>
              <button aria-label={`Tăng ${item.name}`} disabled={item.stock != null && item.quantity >= item.stock}
                onClick={() => setQuantity(item.productId, item.quantity + 1)}>+</button>
              <button className="remove-button" aria-label={`Xóa ${item.name}`} onClick={() => remove(item.productId)}>×</button>
            </div>
          </div>
        ))}
      </div>
      <div className="cart-total">
        <span>Tổng tiền</span>
        <strong>{formatPrice(total)}</strong>
      </div>
      {compact && <Link className="button button-success button-block" to="/cart">Đặt hàng</Link>}
    </section>
  );
}
