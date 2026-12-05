import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { brandService } from "../../services/brandService.js";
import { categoryService } from "../../services/categoryService.js";
import { productService } from "../../services/productService.js";

const EMPTY_FORM = {
  sku: "", name: "", description: "", price: "", quantity: "0", categoryId: "", brandId: "",
};
const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

export default function ProductManagementPage() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [productRows, categoryRows, brandRows] = await Promise.all([
        productService.getAll(), categoryService.getAll(), brandService.getAll(),
      ]);
      setProducts(productRows);
      setCategories(categoryRows);
      setBrands(brandRows);
      setError("");
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không tải được dữ liệu sản phẩm."));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadData(); }, [loadData]);

  function startEdit(product) {
    setEditingId(product.id);
    setForm({
      sku: product.sku ?? "",
      name: product.name ?? "",
      description: product.description ?? "",
      price: product.price ?? "",
      quantity: product.quantity ?? 0,
      categoryId: product.category?.id ?? "",
      brandId: product.brand?.id ?? "",
    });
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
      sku: form.sku.trim(),
      name: form.name.trim(),
      description: form.description.trim(),
      price: Number(form.price),
      quantity: Number(form.quantity),
      category: { id: Number(form.categoryId) },
      brand: { id: Number(form.brandId) },
    };
    try {
      if (editingId == null) await productService.create(request);
      else await productService.update(editingId, request);
      setNotice(editingId == null ? "Đã thêm sản phẩm." : "Đã cập nhật sản phẩm.");
      resetForm();
      await loadData();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không lưu được sản phẩm."));
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(product) {
    if (!window.confirm(`Xóa sản phẩm “${product.name}”?`)) return;
    setError("");
    setNotice("");
    try {
      await productService.remove(product.id);
      if (editingId === product.id) resetForm();
      setNotice("Đã xóa sản phẩm.");
      await loadData();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không xóa được sản phẩm đang được đơn hàng tham chiếu."));
    }
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <span className="eyebrow">CRUD</span>
          <h1>Quản lý sản phẩm</h1>
          <p className="muted">Thông tin SKU, giá, số lượng, loại sản phẩm và thương hiệu.</p>
        </div>
        <span className="admin-count">{products.length} sản phẩm</span>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <form className="admin-form admin-product-form panel" onSubmit={handleSubmit}>
        <h2>{editingId == null ? "Thêm sản phẩm" : `Sửa sản phẩm #${editingId}`}</h2>
        <div className="admin-form-grid">
          <label>Mã SKU<input value={form.sku} onChange={(event) => setForm({ ...form, sku: event.target.value })} maxLength={50} required /></label>
          <label>Tên sản phẩm<input value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} maxLength={200} required /></label>
          <label>Giá bán<input type="number" value={form.price} onChange={(event) => setForm({ ...form, price: event.target.value })} min="0.01" step="0.01" required /></label>
          <label>Số lượng<input type="number" value={form.quantity} onChange={(event) => setForm({ ...form, quantity: event.target.value })} min="0" step="1" required /></label>
          <label>Loại sản phẩm
            <select value={form.categoryId} onChange={(event) => setForm({ ...form, categoryId: event.target.value })} required>
              <option value="">Chọn loại</option>
              {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
            </select>
          </label>
          <label>Thương hiệu
            <select value={form.brandId} onChange={(event) => setForm({ ...form, brandId: event.target.value })} required>
              <option value="">Chọn thương hiệu</option>
              {brands.map((brand) => <option key={brand.id} value={brand.id}>{brand.name}</option>)}
            </select>
          </label>
          <label className="admin-span-all">Mô tả<textarea value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} maxLength={2000} rows={3} /></label>
        </div>
        <div className="admin-form-actions">
          <button className="button button-primary" disabled={saving || !categories.length || !brands.length}>
            {saving ? "Đang lưu…" : editingId == null ? "Thêm sản phẩm" : "Lưu thay đổi"}
          </button>
          {editingId != null && <button type="button" className="button button-secondary" onClick={resetForm}>Hủy sửa</button>}
          {(!categories.length || !brands.length) && <span className="muted">Cần có ít nhất một loại và một thương hiệu trước khi thêm sản phẩm.</span>}
        </div>
      </form>

      <div className="admin-table-wrap panel">
        {loading ? <p className="muted">Đang tải sản phẩm…</p> : products.length === 0 ? <p className="muted">Chưa có sản phẩm.</p> : (
          <table className="admin-table">
            <thead><tr><th>SKU</th><th>Sản phẩm</th><th>Loại</th><th>Thương hiệu</th><th>Tồn</th><th>Giá</th><th>Thao tác</th></tr></thead>
            <tbody>
              {products.map((product) => (
                <tr key={product.id}>
                  <td>{product.sku}</td>
                  <td><strong>{product.name}</strong></td>
                  <td>{product.category?.name ?? "—"}</td>
                  <td>{product.brand?.name ?? "—"}</td>
                  <td>{product.quantity}</td>
                  <td>{money.format(Number(product.price))}</td>
                  <td className="admin-row-actions">
                    <button type="button" className="table-action" onClick={() => startEdit(product)}>Sửa</button>
                    <button type="button" className="table-action table-action-danger" onClick={() => handleDelete(product)}>Xóa</button>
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
