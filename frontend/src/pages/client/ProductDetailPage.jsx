import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useCart } from "../../context/CartContext.jsx";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { inventoryService } from "../../services/inventoryService.js";
import { productService } from "../../services/productService.js";
import { productImageService } from "../../services/productImageService.js";

const formatPrice = (value) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(value);

export default function ProductDetailPage() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [error, setError] = useState("");
  const [images, setImages] = useState([]);
  const [notice, setNotice] = useState("");
  const [stock, setStock] = useState(null);
  const [stockError, setStockError] = useState("");
  const { add } = useCart();

  useEffect(() => {
    let active = true;
    setProduct(null);
    setError("");
    setImages([]);
    setNotice("");
    setStock(null);
    setStockError("");
    productService.getById(id)
      .then((value) => { if (active) setProduct(value); })
      .catch((error) => { if (active) setError(apiErrorMessage(error, "Không tải được sản phẩm.")); });
    inventoryService.getAvailableQuantity(id)
      .then((quantity) => { if (active) setStock(quantity); })
      .catch(() => { if (active) setStockError("Chưa tải được tồn kho. Vui lòng tải lại trang."); });
    productImageService.getAll()
      .then((rows) => { if (active) setImages(rows.filter((image) => String(image.productId) === id)); })
      .catch(() => {});
    return () => { active = false; };
  }, [id]);

  function handleAdd() {
    const added = add({ ...product, quantity: stock }, 1);
    setNotice({ added, message: added ? "Đã thêm vào giỏ hàng." : "Giỏ hàng đã đạt số lượng còn lại." });
  }

  if (error) return <section className="page-shell"><div className="notice notice-error">{error}</div></section>;
  if (!product) return <section className="page-shell loading-state">Đang tải sản phẩm…</section>;

  return (
    <section className="page-shell detail-page">
      <Link className="text-link" to="/products">← Quay lại danh sách</Link>
      <div className="detail-card">
        <div>
          <div className="product-visual detail-visual">
            {images.length > 0 ? (
              <img src={images[0].imageUrl} alt={product.name} style={{ width: "100%", height: "100%", objectFit: "cover" }} />
            ) : (
              <span>{product.name?.slice(0, 1)?.toUpperCase()}</span>
            )}
          </div>
          {images.length > 1 && (
            <div style={{ display: "flex", gap: 8, marginTop: 8, flexWrap: "wrap" }}>
              {images.slice(1).map((image) => (
                <img key={image.id} src={image.imageUrl} alt={product.name} style={{ width: 64, height: 64, objectFit: "cover", borderRadius: 6 }} />
              ))}
            </div>
          )}
        </div>
        <div>
          <span className="eyebrow">CHI TIẾT SẢN PHẨM</span>
          <h1>{product.name}</h1>
          <p className="product-price detail-price">{formatPrice(Number(product.price))}</p>
          {product.description && <p className="muted">{product.description}</p>}
          {stockError ? <p className="notice notice-error" role="alert">{stockError}</p>
            : <p><strong>{stock == null ? "Đang kiểm tra tồn kho…" : stock > 0 ? `Còn ${stock} sản phẩm` : "Hết hàng"}</strong></p>}
          {notice && <div className={`notice notice-${notice.added ? "success" : "error"}`} role="status">{notice.message}</div>}
          <button className="button button-primary" disabled={stock == null || stock <= 0} onClick={handleAdd}>
            Thêm vào giỏ
          </button>
        </div>
      </div>
    </section>
  );
}
