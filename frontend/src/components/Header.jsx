import { Link, NavLink } from "react-router-dom";
import { useCart } from "../context/CartContext.jsx";

export default function Header() {
  const { count } = useCart();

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
          <NavLink to="/admin">Quản trị</NavLink>
        </nav>
        <Link className="cart-nav" to="/cart" aria-label={`Giỏ hàng, ${count} sản phẩm`}>
          <span aria-hidden="true">▣</span>
          <span>Giỏ hàng</span>
          <b>{count}</b>
        </Link>
      </div>
    </header>
  );
}
