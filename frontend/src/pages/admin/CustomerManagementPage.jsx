import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { customerService } from "../../services/customerService.js";

const EMPTY_FORM = { fullName: "", phone: "", email: "", active: true };
const EMPTY_ADDRESS = { receiverName: "", receiverPhone: "", addressLine: "", isDefault: false };

export default function CustomerManagementPage() {
  const [pageData, setPageData] = useState({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [keyword, setKeyword] = useState("");
  const [activeFilter, setActiveFilter] = useState("");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [saving, setSaving] = useState(false);

  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [addressForm, setAddressForm] = useState(EMPTY_ADDRESS);
  const [editingAddressId, setEditingAddressId] = useState(null);
  const [savingAddress, setSavingAddress] = useState(false);

  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadCustomers = useCallback(async () => {
    setLoading(true);
    try {
      const data = await customerService.search({ keyword, active: activeFilter, page, size: 10 });
      setPageData(data);
      setError("");
      setSelectedCustomer((current) => data.content.find((customer) => customer.id === current?.id) ?? current);
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không tải được danh sách khách hàng."));
    } finally {
      setLoading(false);
    }
  }, [keyword, activeFilter, page]);

  useEffect(() => {
    loadCustomers();
  }, [loadCustomers]);

  async function handleSubmit(event) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const payload = {
        fullName: form.fullName.trim(),
        phone: form.phone.trim(),
        email: form.email.trim() || null,
        active: form.active,
      };
      if (editingId) {
        await customerService.update(editingId, payload);
        setNotice(`Đã cập nhật khách hàng #${editingId}.`);
      } else {
        await customerService.create(payload);
        setNotice("Đã thêm khách hàng mới.");
      }
      setForm(EMPTY_FORM);
      setEditingId(null);
      await loadCustomers();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không lưu được thông tin khách hàng."));
    } finally {
      setSaving(false);
    }
  }

  function startEdit(customer) {
    setEditingId(customer.id);
    setForm({
      fullName: customer.fullName ?? "",
      phone: customer.phone ?? "",
      email: customer.email ?? "",
      active: customer.active ?? true,
    });
    setError("");
    setNotice("");
  }

  async function handleDelete(customer) {
    if (!window.confirm(`Xóa khách hàng "${customer.fullName}" và toàn bộ địa chỉ?`)) return;
    setError("");
    setNotice("");
    try {
      await customerService.remove(customer.id);
      if (selectedCustomer?.id === customer.id) setSelectedCustomer(null);
      setNotice(`Đã xóa khách hàng #${customer.id}.`);
      await loadCustomers();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không xóa được khách hàng."));
    }
  }

  async function handleSaveAddress(event) {
    event.preventDefault();
    if (!selectedCustomer) return;
    setSavingAddress(true);
    setError("");
    setNotice("");
    try {
      const payload = {
        receiverName: addressForm.receiverName.trim(),
        receiverPhone: addressForm.receiverPhone.trim(),
        addressLine: addressForm.addressLine.trim(),
        isDefault: addressForm.isDefault,
      };
      if (editingAddressId) {
        await customerService.updateAddress(editingAddressId, payload);
        setNotice("Đã cập nhật địa chỉ nhận hàng.");
      } else {
        await customerService.createAddress(selectedCustomer.id, payload);
        setNotice("Đã thêm địa chỉ nhận hàng.");
      }
      openAddresses(await customerService.getById(selectedCustomer.id));
      await loadCustomers();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không lưu được địa chỉ."));
    } finally {
      setSavingAddress(false);
    }
  }

  async function handleSetDefaultAddress(addressId) {
    if (!selectedCustomer) return;
    setError("");
    setNotice("");
    try {
      await customerService.setDefaultAddress(addressId);
      setNotice("Đã cập nhật địa chỉ mặc định.");
      setSelectedCustomer(await customerService.getById(selectedCustomer.id));
      await loadCustomers();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không đặt được địa chỉ mặc định."));
    }
  }

  async function handleDeleteAddress(addressId) {
    if (!selectedCustomer || !window.confirm("Xóa địa chỉ nhận hàng này?")) return;
    setError("");
    setNotice("");
    try {
      await customerService.removeAddress(addressId);
      setNotice("Đã xóa địa chỉ nhận hàng.");
      setSelectedCustomer(await customerService.getById(selectedCustomer.id));
      await loadCustomers();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không xóa được địa chỉ."));
    }
  }

  function openAddresses(customer) {
    setSelectedCustomer(customer);
    setEditingAddressId(null);
    setAddressForm({
      receiverName: customer.fullName,
      receiverPhone: customer.phone,
      addressLine: "",
      isDefault: false,
    });
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <span className="eyebrow">CUSTOMER SERVICE · PORT 8083</span>
          <h1>Quản lý khách hàng</h1>
          <p className="muted">Quản lý hồ sơ khách hàng, trạng thái hoạt động và sổ địa chỉ nhận hàng.</p>
        </div>
        <span className="admin-count">{pageData.totalElements} khách hàng</span>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <form className="panel admin-form" onSubmit={handleSubmit}>
        <h2>{editingId ? `Sửa khách hàng #${editingId}` : "Thêm khách hàng mới"}</h2>
        <div className="form-grid-3">
          <label>
            Họ tên *
            <input value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} maxLength={150} required />
          </label>
          <label>
            Số điện thoại * (0xxxxxxxxx)
            <input type="tel" pattern="0[0-9]{9,10}" title="Nhập 10 hoặc 11 chữ số, bắt đầu bằng 0"
              value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} required />
          </label>
          <label>
            Email
            <input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} maxLength={150} />
          </label>
        </div>
        <div className="form-inline-actions">
          <label className="checkbox-inline">
            <input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
            Đang hoạt động
          </label>
          <button type="submit" className="button button-primary" disabled={saving}>
            {saving ? "Đang lưu…" : editingId ? "Cập nhật" : "Thêm khách hàng"}
          </button>
          {editingId && (
            <button type="button" className="button" onClick={() => { setEditingId(null); setForm(EMPTY_FORM); }}>
              Hủy sửa
            </button>
          )}
        </div>
      </form>

      <div className="panel filter-bar">
        <input
          type="search"
          placeholder="Tìm theo tên, số điện thoại hoặc email…"
          value={keyword}
          onChange={(e) => { setKeyword(e.target.value); setPage(0); }}
        />
        <select value={activeFilter} onChange={(e) => { setActiveFilter(e.target.value); setPage(0); }}>
          <option value="">Tất cả trạng thái</option>
          <option value="true">Đang hoạt động</option>
          <option value="false">Đã khóa</option>
        </select>
      </div>

      <div className="admin-table-wrap panel">
        {loading ? (
          <p className="muted">Đang tải danh sách khách hàng…</p>
        ) : pageData.content.length === 0 ? (
          <p className="muted">Không có khách hàng phù hợp.</p>
        ) : (
          <table className="admin-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Họ tên</th>
                <th>Liên hệ</th>
                <th>Trạng thái</th>
                <th>Địa chỉ</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {pageData.content.map((c) => (
                <tr key={c.id}>
                  <td><strong>#{c.id}</strong></td>
                  <td><strong>{c.fullName}</strong></td>
                  <td>
                    <span>{c.phone}</span>
                    {c.email && <span className="admin-secondary-line">{c.email}</span>}
                  </td>
                  <td>
                    <span className={`status-badge ${c.active ? "badge-success" : "badge-muted"}`}>
                      {c.active ? "Hoạt động" : "Tạm khóa"}
                    </span>
                  </td>
                  <td>
                    <button type="button" className="table-action" onClick={() => openAddresses(c)}>
                      Sổ địa chỉ ({c.addresses?.length ?? 0})
                    </button>
                  </td>
                  <td className="admin-row-actions">
                    <button type="button" className="table-action" onClick={() => startEdit(c)}>Sửa</button>
                    <button type="button" className="table-action table-action-danger" onClick={() => handleDelete(c)}>Xóa</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}

        {pageData.totalPages > 1 && (
          <div className="pagination-bar">
            <button type="button" className="table-action" disabled={page <= 0} onClick={() => setPage(page - 1)}>← Trước</button>
            <span className="muted">Trang {page + 1} / {pageData.totalPages}</span>
            <button type="button" className="table-action" disabled={page + 1 >= pageData.totalPages} onClick={() => setPage(page + 1)}>Sau →</button>
          </div>
        )}
      </div>

      {selectedCustomer && (
        <div className="panel">
          <div className="admin-page-heading">
            <div>
              <h2>Sổ địa chỉ · {selectedCustomer.fullName} (#{selectedCustomer.id})</h2>
              <p className="muted">Địa chỉ mặc định sẽ được Order Service tự động chọn khi đặt hàng.</p>
            </div>
            <button type="button" className="table-action" disabled={savingAddress} onClick={() => setSelectedCustomer(null)}>Đóng</button>
          </div>

          {selectedCustomer.addresses?.length ? (
            <ul className="address-list">
              {selectedCustomer.addresses.map((addr) => (
                <li key={addr.id} className="address-item">
                  <div>
                    <strong>{addr.receiverName}</strong> · {addr.receiverPhone}
                    {addr.isDefault && <span className="status-badge badge-success" style={{ marginLeft: 8 }}>Mặc định</span>}
                    <div className="admin-secondary-line">{addr.addressLine}</div>
                  </div>
                  <div className="form-inline-actions">
                    <button type="button" className="table-action" disabled={savingAddress} onClick={() => {
                      setEditingAddressId(addr.id);
                      setAddressForm(addr);
                    }}>Sửa</button>
                    {!addr.isDefault && (
                      <button type="button" className="table-action" disabled={savingAddress} onClick={() => handleSetDefaultAddress(addr.id)}>
                        Đặt mặc định
                      </button>
                    )}
                    <button type="button" className="table-action table-action-danger" disabled={savingAddress} onClick={() => handleDeleteAddress(addr.id)}>
                      Xóa
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <p className="muted">Khách hàng chưa có địa chỉ nhận hàng.</p>
          )}

          <form className="admin-form" onSubmit={handleSaveAddress} style={{ marginTop: 16 }}>
            <h3>{editingAddressId ? "Sửa địa chỉ" : "Thêm địa chỉ mới"}</h3>
            <div className="form-grid-3">
              <label>
                Người nhận *
                <input value={addressForm.receiverName} maxLength={150} onChange={(e) => setAddressForm({ ...addressForm, receiverName: e.target.value })} required />
              </label>
              <label>
                SĐT người nhận *
                <input type="tel" pattern="0[0-9]{9,10}" title="Nhập 10 hoặc 11 chữ số, bắt đầu bằng 0"
                  value={addressForm.receiverPhone} onChange={(e) => setAddressForm({ ...addressForm, receiverPhone: e.target.value })} required />
              </label>
              <label>
                Địa chỉ chi tiết *
                <input value={addressForm.addressLine} maxLength={500} onChange={(e) => setAddressForm({ ...addressForm, addressLine: e.target.value })} required />
              </label>
            </div>
            <div className="form-inline-actions">
              <label className="checkbox-inline">
                <input type="checkbox" checked={addressForm.isDefault} onChange={(e) => setAddressForm({ ...addressForm, isDefault: e.target.checked })} />
                Đặt làm địa chỉ mặc định
              </label>
              <button type="submit" className="button button-primary" disabled={savingAddress}>
                {savingAddress ? "Đang lưu…" : editingAddressId ? "Lưu địa chỉ" : "Thêm địa chỉ"}
              </button>
              {editingAddressId && <button type="button" className="button button-secondary" disabled={savingAddress}
                onClick={() => openAddresses(selectedCustomer)}>Hủy sửa</button>}
            </div>
          </form>
        </div>
      )}
    </section>
  );
}
