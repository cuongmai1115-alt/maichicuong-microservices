import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import Cart from "../../components/Cart.jsx";
import ProductCard from "../../components/ProductCard.jsx";
import { useCart } from "../../context/CartContext.jsx";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { inventoryService } from "../../services/inventoryService.js";
import { productService } from "../../services/productService.js";
import { productImageService } from "../../services/productImageService.js";

export default function ProductListPage() {
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [stockError, setStockError] = useState("");
  const [availability, setAvailability] = useState(null);
  const [query, setQuery] = useState("");
  const [imageByProduct, setImageByProduct] = useState({});
  const { add } = useCart();

  useEffect(() => {
    let active = true;
    Promise.allSettled([productService.getAll(), inventoryService.getAvailability()])
      .then(([catalog, stock]) => {
        if (!active) return;
        if (catalog.status === "fulfilled") setProducts(catalog.value);
        else setError(apiErrorMessage(catalog.reason, "Không tải được danh sách sản phẩm."));
        if (stock.status === "fulfilled") setAvailability(stock.value);
        else setStockError("Chưa tải được tồn kho. Vui lòng tải lại trang trước khi đặt hàng.");
      })
      .finally(() => { if (active) setLoading(false); });
    // Lấy ảnh đầu tiên của mỗi sản phẩm (không có ảnh thì vẫn hiện chữ cái đầu)
    productImageService.getAll()
      .then((images) => {
        if (!active) return;
        const map = {};
        images.forEach((image) => {
          const productId = image.productId;
          if (productId != null && !map[productId]) map[productId] = image.imageUrl;
        });
        setImageByProduct(map);
      })
      .catch(() => {});
    return () => { active = false; };
  }, []);

  const handleAdd = (product) => {
    const added = add(product, 1);
    setNotice({
      added,
      message: added ? `Đã thêm ${product.name} vào giỏ hàng.` : `Giỏ hàng đã đạt số lượng còn lại của ${product.name}.`,
    });
  };

  const keyword = query.trim().toLocaleLowerCase("vi-VN");
  const visibleProducts = products.filter((product) =>
    [product.name, product.sku].some((value) => value?.toLocaleLowerCase("vi-VN").includes(keyword)));

  return (
    <section className="page-shell catalog-page">
      <div className="section-heading">
        <div>
          <span className="eyebrow">CỬA HÀNG</span>
          <h1>Danh sách sản phẩm</h1>
        </div>
        <Link className="button button-secondary" to="/cart">Xem giỏ hàng</Link>
      </div>

      {notice && <div className={`notice notice-${notice.added ? "success" : "error"}`} role="status">{notice.message}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}
      {stockError && !error && <div className="notice notice-error" role="alert">{stockError}</div>}
      {loading && <div className="loading-state" role="status">Đang tải sản phẩm và tồn kho…</div>}

      {!loading && !error && (
        <div className="shop-layout">
          <div className="catalog-results">
            <div className="filter-bar panel">
              <input type="search" aria-label="Tìm sản phẩm" placeholder="Tìm theo tên hoặc mã SKU"
                value={query} onChange={(event) => setQuery(event.target.value)} />
            </div>
            <div className="product-grid">
              {visibleProducts.map((product) => (
                <ProductCard key={product.id} product={{ ...product, quantity: availability ? availability[product.id] ?? 0 : null }}
                  imageUrl={imageByProduct[product.id]} onAdd={handleAdd} />
              ))}
              {visibleProducts.length === 0 && <p className="muted">{keyword ? "Không tìm thấy sản phẩm." : "Chưa có sản phẩm."}</p>}
            </div>
          </div>
          <Cart compact />
        </div>
      )}
    </section>
  );
}
