import { Link } from "react-router-dom";

const formatPrice = (value) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(value);

export default function ProductCard({ product, onAdd }) {
  return (
    <article className="product-card">
      <Link className="product-visual" to={`/products/${product.id}`} aria-label={`Xem ${product.name}`}>
        <span>{product.name?.slice(0, 1)?.toUpperCase() || "S"}</span>
      </Link>
      <div className="product-card-body">
        <Link className="product-name" to={`/products/${product.id}`}>{product.name}</Link>
        <div className="product-price">{formatPrice(Number(product.price))}</div>
        <button className="button button-primary button-block" onClick={() => onAdd(product)}>
          Thêm vào giỏ
        </button>
      </div>
    </article>
  );
}
