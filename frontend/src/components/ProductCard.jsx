import { Link } from "react-router-dom";

const formatPrice = (value) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(value);

export default function ProductCard({ product, imageUrl, onAdd }) {
  const unknownStock = product.quantity == null;
  const stockLabel = unknownStock ? "Chưa tải được tồn kho"
    : product.quantity > 0 ? `Còn ${product.quantity} sản phẩm` : "Hết hàng";

  return (
    <article className="product-card">
      <Link className="product-visual" to={`/products/${product.id}`} aria-label={`Xem ${product.name}`}>
        {imageUrl ? (
          <img src={imageUrl} alt={product.name} loading="lazy" style={{ width: "100%", height: "100%", objectFit: "cover" }} />
        ) : (
          <span>{product.name?.slice(0, 1)?.toUpperCase() || "S"}</span>
        )}
      </Link>
      <div className="product-card-body">
        <Link className="product-name" to={`/products/${product.id}`}>{product.name}</Link>
        <div className="product-price">{formatPrice(Number(product.price))}</div>
        <div className="muted">{stockLabel}</div>
        <button className="button button-primary button-block" disabled={unknownStock || product.quantity <= 0} onClick={() => onAdd(product)}>
          Thêm vào giỏ
        </button>
      </div>
    </article>
  );
}
