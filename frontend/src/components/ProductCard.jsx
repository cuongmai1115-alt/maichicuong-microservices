import { Link } from "react-router-dom";

const formatPrice = (value) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(value);

export default function ProductCard({ product, imageUrl, onAdd }) {
  const outOfStock = (product.quantity ?? 0) <= 0;

  return (
    <article className="product-card">
      <Link className="product-visual" to={`/products/${product.id}`} aria-label={`Xem ${product.name}`}>
        {imageUrl ? (
          <img src={imageUrl} alt={product.name} style={{ width: "100%", height: "100%", objectFit: "cover" }} />
        ) : (
          <span>{product.name?.slice(0, 1)?.toUpperCase() || "S"}</span>
        )}
      </Link>
      <div className="product-card-body">
        <Link className="product-name" to={`/products/${product.id}`}>{product.name}</Link>
        <div className="product-price">{formatPrice(Number(product.price))}</div>
        <div className="muted">{outOfStock ? "Hết hàng" : `Còn ${product.quantity} sản phẩm`}</div>
        <button className="button button-primary button-block" disabled={outOfStock} onClick={() => onAdd(product)}>
          {outOfStock ? "Hết hàng" : "Thêm vào giỏ"}
        </button>
      </div>
    </article>
  );
}
