import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";

const EMPTY_FORM = { name: "", description: "" };

export default function ReferenceDataPage({ title, resource }) {
  const [rows, setRows] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadRows = useCallback(async () => {
    setLoading(true);
    try {
      setRows(await resource.getAll());
      setError("");
    } catch (requestError) {
      setError(apiErrorMessage(requestError, `Không tải được danh sách ${title.toLowerCase()}.`));
    } finally {
      setLoading(false);
    }
  }, [resource, title]);

  useEffect(() => { loadRows(); }, [loadRows]);

  function startEdit(row) {
    setEditingId(row.id);
    setForm({ name: row.name ?? "", description: row.description ?? "" });
    setNotice("");
    setError("");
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
    try {
      if (editingId == null) await resource.create(form);
      else await resource.update(editingId, form);
      setNotice(editingId == null ? `Đã thêm ${title.toLowerCase()}.` : `Đã cập nhật ${title.toLowerCase()}.`);
      resetForm();
      await loadRows();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không lưu được dữ liệu."));
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(row) {
    if (!window.confirm(`Xóa “${row.name}”?`)) return;
    setError("");
    setNotice("");
    try {
      await resource.remove(row.id);
      setNotice(`Đã xóa ${title.toLowerCase()}.`);
      if (editingId === row.id) resetForm();
      await loadRows();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không xóa được dữ liệu đang được sử dụng."));
    }
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <span className="eyebrow">CRUD</span>
          <h1>{title}</h1>
          <p className="muted">Thêm, xem, sửa và xóa dữ liệu qua Product Service.</p>
        </div>
        <span className="admin-count">{rows.length} mục</span>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <div className="admin-workspace">
        <form className="admin-form panel" onSubmit={handleSubmit}>
          <h2>{editingId == null ? `Thêm ${title.toLowerCase()}` : `Sửa ${title.toLowerCase()}`}</h2>
          <label>
            Tên
            <input value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })}
              maxLength={100} required />
          </label>
          <label>
            Mô tả
            <textarea value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })}
              maxLength={500} rows={4} />
          </label>
          <div className="admin-form-actions">
            <button className="button button-primary" disabled={saving}>
              {saving ? "Đang lưu…" : editingId == null ? "Thêm mới" : "Lưu thay đổi"}
            </button>
            {editingId != null && <button type="button" className="button button-secondary" onClick={resetForm}>Hủy sửa</button>}
          </div>
        </form>

        <div className="admin-table-wrap panel">
          {loading ? <p className="muted">Đang tải dữ liệu…</p> : rows.length === 0 ? <p className="muted">Chưa có dữ liệu.</p> : (
            <table className="admin-table">
              <thead><tr><th>ID</th><th>Tên</th><th>Mô tả</th><th>Thao tác</th></tr></thead>
              <tbody>
                {rows.map((row) => (
                  <tr key={row.id}>
                    <td>#{row.id}</td>
                    <td><strong>{row.name}</strong></td>
                    <td>{row.description || <span className="muted">—</span>}</td>
                    <td className="admin-row-actions">
                      <button type="button" className="table-action" onClick={() => startEdit(row)}>Sửa</button>
                      <button type="button" className="table-action table-action-danger" onClick={() => handleDelete(row)}>Xóa</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </section>
  );
}
