import { Link } from "react-router-dom";

export default function HomePage() {
  return (
    <section className="hero page-shell">
      <div className="hero-copy">
        <span className="eyebrow">MUA SẮM TRỰC TUYẾN</span>
        <h1>Sản phẩm bạn cần,<br />ngay trong tầm tay.</h1>
        <p>Khám phá danh sách sản phẩm và đặt hàng nhanh chóng.</p>
        <Link className="button button-primary" to="/products">Khám phá sản phẩm</Link>
      </div>
      <div className="hero-art" aria-hidden="true">
        <div className="hero-art-card hero-art-card-one">ĐIỆN TỬ</div>
        <div className="hero-art-card hero-art-card-two">SHOP</div>
        <span className="hero-orbit">S</span>
      </div>
    </section>
  );
}
