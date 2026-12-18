import { Link, NavLink } from "react-router-dom";
import { useCart } from "../context/CartContext.jsx";
import { useCurrentUser } from "../services/authService.js";

export default function Header() {
  const { count } = useCart();
  const user = useCurrentUser();

  return (
    <header className="site-header">
      <div className="header-inner">
        <Link className="brand" to="/" aria-label="ShopOnline - trang chủ">
          <span className="brand-mark">S</span>
          <span>ShopOnline</span>
        </Link>
        <nav className="main-nav" aria-label="Điều hướng chính">
          <NavLink to="/" end>Trang chủ</NavLink>
          <NavLink to="/products">Sản phẩm</NavLink>
          <NavLink to="/orders">Đơn hàng</NavLink>
          <NavLink to="/admin">Quản trị</NavLink>
        </nav>
        <div className="header-actions">
          <Link className="user-chip" to="/login" title="Đổi tài khoản giả lập">
            <span>{user.fullName}</span>
            <small>{user.role}</small>
          </Link>
          <Link className="cart-nav" to="/cart" aria-label={`Giỏ hàng, ${count} sản phẩm`}>
            <span>Giỏ hàng</span>
            <b>{count}</b>
          </Link>
        </div>
      </div>
    </header>
  );
}
