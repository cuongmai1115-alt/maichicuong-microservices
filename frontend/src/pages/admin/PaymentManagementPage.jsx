import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { canPayOrder, ORDER_STATUS_LABELS, orderService } from "../../services/orderService.js";
import { paymentService } from "../../services/paymentService.js";

const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });
const dateTime = new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" });

const STATUS_BADGE = {
  PENDING: "badge-warning",
  PAID: "badge-success",
  FAILED: "badge-danger",
  REFUNDED: "badge-info",
};

export default function PaymentManagementPage() {
  const [pageData, setPageData] = useState({ content: [], page: 0, totalElements: 0, totalPages: 0 });
  const [orders, setOrders] = useState([]);
  const [statusFilter, setStatusFilter] = useState("");
  const [methodFilter, setMethodFilter] = useState("");
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const [orderId, setOrderId] = useState("");
  const [amount, setAmount] = useState("");
  const [method, setMethod] = useState("BANK_TRANSFER");
  const [note, setNote] = useState("");
  const [creating, setCreating] = useState(false);
  const [editingPayment, setEditingPayment] = useState(null);
  const [orderListError, setOrderListError] = useState("");

  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadPayments = useCallback(async () => {
    setLoading(true);
    try {
      const [data, orderList] = await Promise.all([
        paymentService.search({ status: statusFilter, method: methodFilter, keyword, page, size: 10 }),
        orderService.getAll().then((rows) => {
          setOrderListError("");
          return rows;
        }).catch(() => {
          setOrderListError("Không tải được danh sách đơn hàng để tạo giao dịch.");
          return [];
        }),
      ]);
      setPageData(data);
      setOrders(orderList);
      setError("");
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không tải được danh sách giao dịch thanh toán."));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, methodFilter, keyword, page]);

  useEffect(() => {
    loadPayments();
  }, [loadPayments]);

  function handleSelectOrder(selectedId) {
    setOrderId(selectedId);
    const found = orders.find((o) => String(o.id) === String(selectedId));
    setAmount(found ? String(found.totalAmount) : "");
  }

  function resetForm() {
    setEditingPayment(null);
    setOrderId("");
    setAmount("");
    setMethod("BANK_TRANSFER");
    setNote("");
  }

  function editPayment(payment) {
    setEditingPayment(payment);
    setOrderId(String(payment.orderId));
    setAmount(String(payment.amount));
    setMethod(payment.method);
    setNote(payment.note ?? "");
  }

  async function handleCreate(event) {
    event.preventDefault();
    setCreating(true);
    setError("");
    setNotice("");
    try {
      const data = { method, note: note.trim() || null };
      if (editingPayment) {
        const updated = await paymentService.update(editingPayment.id, data);
        setNotice(`Đã cập nhật giao dịch ${updated.transactionCode}.`);
      } else {
        const created = await paymentService.create({ ...data, orderId: Number(orderId), amount: Number(amount) });
        setNotice(`Đã tạo giao dịch ${created.transactionCode} cho đơn #${created.orderId}.`);
      }
      resetForm();
      await loadPayments();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không lưu được giao dịch thanh toán."));
    } finally {
      setCreating(false);
    }
  }

  async function runAction(id, actionFn, successMsg) {
    setBusyId(id);
    setError("");
    setNotice("");
    try {
      await actionFn(id);
      setNotice(successMsg);
      await loadPayments();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Thao tác thất bại."));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <h1>Quản lý thanh toán</h1>
        </div>
        <span className="admin-count">{pageData.totalElements} giao dịch</span>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}
      {orderListError && <p className="notice notice-error" role="alert">{orderListError}</p>}

      <form className="panel admin-form" onSubmit={handleCreate}>
        <h2>{editingPayment ? `Sửa giao dịch ${editingPayment.transactionCode}` : "Tạo giao dịch thanh toán"}</h2>
        <div className="form-grid-4">
          <label>
            Đơn hàng *
            <select value={orderId} onChange={(e) => handleSelectOrder(e.target.value)} required disabled={Boolean(editingPayment)}>
              <option value="">-- Chọn đơn hàng --</option>
              {editingPayment ? <option value={editingPayment.orderId}>#{editingPayment.orderId}</option> : orders.filter(canPayOrder).map((o) => (
                <option key={o.id} value={o.id}>
                  #{o.id} · {o.customerName} ({ORDER_STATUS_LABELS[o.status] ?? o.status})
                </option>
              ))}
            </select>
          </label>
          <label>
            Số tiền (VND) *
            <input type="text" value={amount ? money.format(Number(amount)) : ""} readOnly />
          </label>
          <label>
            Phương thức *
            <select value={method} onChange={(e) => setMethod(e.target.value)}>
              <option value="BANK_TRANSFER">Chuyển khoản (BANK_TRANSFER)</option>
              <option value="COD">Thu hộ khi giao (COD)</option>
            </select>
          </label>
          <label>
            Ghi chú
            <input value={note} onChange={(e) => setNote(e.target.value)} maxLength={500} placeholder="Nội dung thanh toán…" />
          </label>
        </div>
        <div className="form-inline-actions">
          <button type="submit" className="button button-primary" disabled={creating || busyId !== null || !orderId}>
            {creating ? "Đang lưu…" : editingPayment ? "Lưu giao dịch" : "Tạo giao dịch"}
          </button>
          {editingPayment && <button type="button" className="button button-secondary" disabled={creating} onClick={resetForm}>Hủy sửa</button>}
        </div>
      </form>

      <div className="panel filter-bar">
        <input
          type="search"
          placeholder="Tìm theo mã giao dịch (PAY…)…"
          value={keyword}
          onChange={(e) => { setKeyword(e.target.value); setPage(0); }}
        />
        <select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}>
          <option value="">Tất cả trạng thái</option>
          <option value="PENDING">PENDING</option>
          <option value="PAID">PAID</option>
          <option value="FAILED">FAILED</option>
          <option value="REFUNDED">REFUNDED</option>
        </select>
        <select value={methodFilter} onChange={(e) => { setMethodFilter(e.target.value); setPage(0); }}>
          <option value="">Tất cả phương thức</option>
          <option value="BANK_TRANSFER">BANK_TRANSFER</option>
          <option value="COD">COD</option>
        </select>
        <button type="button" className="table-action" onClick={loadPayments}>Làm mới</button>
      </div>

      <div className="admin-table-wrap panel">
        {loading ? (
          <p className="muted">Đang tải giao dịch…</p>
        ) : pageData.content.length === 0 ? (
          <p className="muted">Không có giao dịch thanh toán phù hợp.</p>
        ) : (
          <table className="admin-table">
            <thead>
              <tr>
                <th>Mã GD</th>
                <th>Đơn hàng</th>
                <th>Số tiền</th>
                <th>Phương thức</th>
                <th>Trạng thái</th>
                <th>Thời gian</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {pageData.content.map((p) => {
                const order = orders.find((row) => row.id === p.orderId);
                const canConfirm = order && canPayOrder(order)
                  && (p.method !== "COD" || ["SHIPPED", "DELIVERED"].includes(order.status));
                return (
                <tr key={p.id}>
                  <td>
                    <strong>{p.transactionCode}</strong>
                    {p.note && <span className="admin-secondary-line">{p.note}</span>}
                  </td>
                  <td><strong>#{p.orderId}</strong></td>
                  <td>{money.format(Number(p.amount))}</td>
                  <td>{p.method}</td>
                  <td>
                    <span className={`status-badge ${STATUS_BADGE[p.status] || "badge-muted"}`}>{p.status}</span>
                  </td>
                  <td>
                    <span>{p.createdAt ? dateTime.format(new Date(p.createdAt)) : "—"}</span>
                    {p.paidAt && <span className="admin-secondary-line">Thu: {dateTime.format(new Date(p.paidAt))}</span>}
                    {p.refundedAt && <span className="admin-secondary-line">Hoàn: {dateTime.format(new Date(p.refundedAt))}</span>}
                  </td>
                  <td className="admin-row-actions">
                    {p.status === "PENDING" && (
                      <>
                        <button type="button" className="table-action" disabled={creating || busyId !== null}
                          onClick={() => editPayment(p)}>Sửa</button>
                        <button type="button" className="table-action" disabled={busyId !== null || !canConfirm}
                          title={p.method === "COD" && !canConfirm ? "Xác nhận thu COD khi đơn đang giao" : undefined}
                          onClick={() => runAction(p.id, paymentService.confirm, `Đã xác nhận thanh toán ${p.transactionCode}.`)}>
                          Xác nhận
                        </button>
                        <button type="button" className="table-action table-action-danger" disabled={busyId === p.id}
                          onClick={() => runAction(p.id, paymentService.markFailed, `Đã đánh dấu thất bại ${p.transactionCode}.`)}>
                          Thất bại
                        </button>
                      </>
                    )}
                    {p.status === "PAID" && order?.status === "CANCELLED" && (
                      <button type="button" className="table-action" disabled={busyId === p.id}
                        onClick={() => runAction(p.id, paymentService.refund, `Đã hoàn tiền giao dịch ${p.transactionCode}.`)}>
                        Hoàn tiền
                      </button>
                    )}
                    {(p.status === "PENDING" || p.status === "FAILED") && (
                      <button type="button" className="table-action table-action-danger" disabled={busyId === p.id}
                        onClick={() => {
                          if (window.confirm(`Xóa giao dịch ${p.transactionCode}?`)) {
                            runAction(p.id, paymentService.remove, `Đã xóa giao dịch ${p.transactionCode}.`);
                          }
                        }}>
                        Xóa
                      </button>
                    )}
                  </td>
                </tr>
                );
              })}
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
    </section>
  );
}
