import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useCart } from "../../context/CartContext.jsx";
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
  const { add } = useCart();

  useEffect(() => {
    productService.getById(id)
      .then(setProduct)
      .catch((err) => setError(err.response?.data?.message || "Không tải được sản phẩm."));
    productImageService.getAll()
      .then((rows) => setImages(rows.filter((image) => String(image.product?.id) === String(id))))
      .catch(() => {});
  }, [id]);

  function handleAdd() {
    const added = add(product, 1);
    setNotice(added ? "Đã thêm vào giỏ hàng." : `Chỉ còn ${product.quantity} sản phẩm, không thể thêm nữa.`);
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
          <p className="muted">Giá và thông tin được cung cấp bởi Product Service.</p>
          <p><strong>{product.quantity > 0 ? `Còn ${product.quantity} sản phẩm` : "Hết hàng"}</strong></p>
          {notice && <div className="notice notice-success" role="status">{notice}</div>}
          <button className="button button-primary" disabled={product.quantity <= 0} onClick={handleAdd}>
            {product.quantity > 0 ? "Thêm vào giỏ" : "Hết hàng"}
          </button>
        </div>
      </div>
    </section>
  );
}
