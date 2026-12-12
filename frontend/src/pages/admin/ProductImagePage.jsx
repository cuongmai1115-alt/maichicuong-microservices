import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { productImageService } from "../../services/productImageService.js";
import { productService } from "../../services/productService.js";

const EMPTY_FORM = { productId: "", imageUrl: "" };

export default function ProductImagePage() {
  const [images, setImages] = useState([]);
  const [products, setProducts] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [imageRows, productRows] = await Promise.all([
        productImageService.getAll(), productService.getAll(),
      ]);
      setImages(imageRows);
      setProducts(productRows);
      setError("");
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không tải được danh sách ảnh sản phẩm."));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadData(); }, [loadData]);

  function startEdit(image) {
    setEditingId(image.id);
    setForm({ productId: image.product?.id ?? "", imageUrl: image.imageUrl ?? "" });
    setError("");
    setNotice("");
  }

  function resetForm() {
    setEditingId(null);
    setForm(EMPTY_FORM);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    const request = {
      product: { id: Number(form.productId) },
      imageUrl: form.imageUrl.trim(),
    };
    try {
      if (editingId == null) await productImageService.create(request);
      else await productImageService.update(editingId, request);
      setNotice(editingId == null ? "Đã thêm ảnh sản phẩm." : "Đã cập nhật ảnh sản phẩm.");
      resetForm();
      await loadData();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không lưu được ảnh sản phẩm."));
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(image) {
    if (!window.confirm(`Xóa ảnh #${image.id}?`)) return;
    setError("");
    setNotice("");
    try {
      await productImageService.remove(image.id);
      if (editingId === image.id) resetForm();
      setNotice("Đã xóa ảnh sản phẩm.");
      await loadData();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không xóa được ảnh sản phẩm."));
    }
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <span className="eyebrow">CRUD</span>
          <h1>Quản lý ảnh sản phẩm</h1>
          <p className="muted">Gắn đường dẫn ảnh (URL) cho từng sản phẩm. Ảnh đầu tiên được hiển thị ở cửa hàng.</p>
        </div>
        <span className="admin-count">{images.length} ảnh</span>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <form className="admin-form panel" onSubmit={handleSubmit}>
        <h2>{editingId == null ? "Thêm ảnh" : `Sửa ảnh #${editingId}`}</h2>
        <div className="admin-form-grid">
          <label>Sản phẩm
            <select value={form.productId} onChange={(event) => setForm({ ...form, productId: event.target.value })} required>
              <option value="">Chọn sản phẩm</option>
              {products.map((product) => <option key={product.id} value={product.id}>{product.name}</option>)}
            </select>
          </label>
          <label>Đường dẫn ảnh (URL)
            <input type="url" value={form.imageUrl} onChange={(event) => setForm({ ...form, imageUrl: event.target.value })}
              maxLength={500} placeholder="https://..." required />
          </label>
        </div>
        {form.imageUrl && (
          <img src={form.imageUrl} alt="Xem trước" style={{ maxWidth: 160, maxHeight: 120, objectFit: "cover", borderRadius: 8, marginTop: 8 }} />
        )}
        <div className="admin-form-actions">
          <button className="button button-primary" disabled={saving || !products.length}>
            {saving ? "Đang lưu…" : editingId == null ? "Thêm ảnh" : "Lưu thay đổi"}
          </button>
          {editingId != null && <button type="button" className="button button-secondary" onClick={resetForm}>Hủy sửa</button>}
          {!products.length && <span className="muted">Cần có ít nhất một sản phẩm trước khi thêm ảnh.</span>}
        </div>
      </form>

      <div className="admin-table-wrap panel">
        {loading ? <p className="muted">Đang tải ảnh…</p> : images.length === 0 ? <p className="muted">Chưa có ảnh sản phẩm.</p> : (
          <table className="admin-table">
            <thead><tr><th>Mã</th><th>Ảnh</th><th>Sản phẩm</th><th>URL</th><th>Thao tác</th></tr></thead>
            <tbody>
              {images.map((image) => (
                <tr key={image.id}>
                  <td>#{image.id}</td>
                  <td><img src={image.imageUrl} alt={image.product?.name ?? ""} style={{ width: 64, height: 48, objectFit: "cover", borderRadius: 6 }} /></td>
                  <td><strong>{image.product?.name ?? "—"}</strong></td>
                  <td className="admin-url-cell" title={image.imageUrl}>{image.imageUrl}</td>
                  <td className="admin-row-actions">
                    <button type="button" className="table-action" onClick={() => startEdit(image)}>Sửa</button>
                    <button type="button" className="table-action table-action-danger" onClick={() => handleDelete(image)}>Xóa</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}
