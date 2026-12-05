import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useCart } from "../../context/CartContext.jsx";
import { productService } from "../../services/productService.js";

const formatPrice = (value) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(value);

export default function ProductDetailPage() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [error, setError] = useState("");
  const { add } = useCart();

  useEffect(() => {
    productService.getById(id)
      .then(setProduct)
      .catch((err) => setError(err.response?.data?.message || "Không tải được sản phẩm."));
  }, [id]);

  if (error) return <section className="page-shell"><div className="notice notice-error">{error}</div></section>;
  if (!product) return <section className="page-shell loading-state">Đang tải sản phẩm…</section>;

  return (
    <section className="page-shell detail-page">
      <Link className="text-link" to="/products">← Quay lại danh sách</Link>
      <div className="detail-card">
        <div className="product-visual detail-visual"><span>{product.name?.slice(0, 1)?.toUpperCase()}</span></div>
        <div>
          <span className="eyebrow">CHI TIẾT SẢN PHẨM</span>
          <h1>{product.name}</h1>
          <p className="product-price detail-price">{formatPrice(Number(product.price))}</p>
          <p className="muted">Giá và thông tin được cung cấp bởi Product Service.</p>
          <button className="button button-primary" onClick={() => add(product, 1)}>Thêm vào giỏ</button>
        </div>
      </div>
    </section>
  );
}
