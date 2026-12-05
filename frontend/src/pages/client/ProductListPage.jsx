import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import Cart from "../../components/Cart.jsx";
import ProductCard from "../../components/ProductCard.jsx";
import { useCart } from "../../context/CartContext.jsx";
import { productService } from "../../services/productService.js";

export default function ProductListPage() {
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const { add } = useCart();

  useEffect(() => {
    let active = true;
    productService.getAll()
      .then((data) => { if (active) setProducts(data); })
      .catch((err) => { if (active) setError(err.response?.data?.message || "Không tải được danh sách sản phẩm."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const handleAdd = (product) => {
    add(product, 1);
    setNotice(`Đã thêm ${product.name} vào giỏ hàng.`);
    window.setTimeout(() => setNotice(""), 2500);
  };

  return (
    <section className="page-shell catalog-page">
      <div className="section-heading">
        <div>
          <span className="eyebrow">CỬA HÀNG</span>
          <h1>Danh sách sản phẩm</h1>
          <p>Sản phẩm được tải trực tiếp từ Product Service.</p>
        </div>
        <Link className="button button-secondary" to="/cart">Xem giỏ hàng</Link>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}
      {loading && <div className="loading-state">Đang tải sản phẩm…</div>}

      {!loading && !error && (
        <div className="shop-layout">
          <div className="product-grid">
            {products.map((product) => (
              <ProductCard key={product.id} product={product} onAdd={handleAdd} />
            ))}
            {products.length === 0 && <p className="muted">Chưa có sản phẩm.</p>}
          </div>
          <Cart compact />
        </div>
      )}
    </section>
  );
}
