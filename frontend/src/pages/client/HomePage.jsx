import { Link } from "react-router-dom";

// Kệ hàng minh hoạ ở trang chủ: mỗi dòng là một món, giá trên nhãn vàng
const shelfItems = [
  { name: "Sữa tươi", note: "Hộp 1 lít", price: "32.500 ₫" },
  { name: "Bánh mì sandwich", note: "Gói 400 g", price: "24.000 ₫" },
  { name: "Nước suối", note: "Thùng 24 chai", price: "96.000 ₫" },
];

export default function HomePage() {
  return (
    <section className="hero page-shell">
      <div className="hero-copy">
        <h1>Đồ dùng hằng ngày, giá ghi rõ trên từng món.</h1>
        <p>Chọn sản phẩm, xem còn bao nhiêu trong kho và đặt hàng ngay. Đơn được xác nhận khi cửa hàng giữ hàng cho bạn.</p>
        <div className="hero-actions">
          <Link className="button button-primary" to="/products">Xem sản phẩm</Link>
          <Link className="button button-secondary" to="/cart">Mở giỏ hàng</Link>
        </div>
      </div>
      <div className="hero-shelf" aria-hidden="true">
        {shelfItems.map((item) => (
          <div className="shelf-row" key={item.name}>
            <span className="shelf-name">{item.name}<small>{item.note}</small></span>
            <span className="product-price">{item.price}</span>
          </div>
        ))}
      </div>
    </section>
  );
}
