import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { canCancelOrder, ORDER_STATUS_LABELS, orderService, PAYMENT_STATUS_LABELS } from "../../services/orderService.js";

const NEXT_STATUS = { CONFIRMED: "PROCESSING", PROCESSING: "SHIPPED", SHIPPED: "DELIVERED", COMPLETING: "DELIVERED" };
const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });
const dateTime = new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" });

const PAYMENT_BADGE = {
  PAID: "badge-success",
  UNPAID: "badge-warning",
  REFUND_REQUESTED: "badge-info",
  REFUNDED: "badge-muted",
};

export default function OrderManagementPage() {
  const [orders, setOrders] = useState([]);
  const [statusDrafts, setStatusDrafts] = useState({});
  const [savingId, setSavingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadOrders = useCallback(async () => {
    setLoading(true);
    try {
      const rows = await orderService.getAll();
      setOrders(rows);
      setStatusDrafts(Object.fromEntries(rows.map((order) => [order.id, order.status])));
      setError("");
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không tải được danh sách đơn hàng."));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadOrders(); }, [loadOrders]);

  async function saveStatus(order) {
    setSavingId(order.id);
    setError("");
    setNotice("");
    try {
      const updated = await orderService.update(order.id, {
        customerName: order.customerName,
        customerPhone: order.customerPhone,
        shippingAddress: order.shippingAddress,
        totalAmount: Number(order.totalAmount),
        status: statusDrafts[order.id] ?? order.status,
      });
      setNotice(updated.status === "COMPLETING"
        ? `Đơn #${order.id} đang chờ kho xác nhận xuất hàng.`
        : `Đã cập nhật trạng thái đơn #${order.id}.`);
      await loadOrders();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không cập nhật được trạng thái đơn hàng."));
    } finally {
      setSavingId(null);
    }
  }

  async function cancelOrder(order) {
    if (!window.confirm(`Hủy đơn hàng #${order.id}? Hệ thống sẽ tự động hoàn kho và hoàn tiền (nếu đã thanh toán).`)) return;
    setSavingId(order.id);
    setError("");
    setNotice("");
    try {
      await orderService.cancel(order.id);
      setNotice(`Đã hủy đơn hàng #${order.id} và gửi sự kiện hoàn kho / hoàn tiền.`);
      await loadOrders();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không hủy được đơn hàng."));
    } finally {
      setSavingId(null);
    }
  }

  async function deleteOrder(order) {
    if (!window.confirm(`Xóa đơn hàng #${order.id}?`)) return;
    setSavingId(order.id);
    setError("");
    setNotice("");
    try {
      await orderService.remove(order.id);
      setNotice(`Đã xóa đơn hàng #${order.id}.`);
      await loadOrders();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không xóa được đơn hàng."));
    } finally {
      setSavingId(null);
    }
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <h1>Quản lý đơn hàng</h1>
        </div>
        <div className="form-inline-actions">
          <span className="admin-count">{orders.length} đơn hàng</span>
          <button type="button" className="table-action" disabled={loading || savingId !== null} onClick={loadOrders}>Làm mới</button>
        </div>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <div className="admin-table-wrap panel">
        {loading ? <p className="muted">Đang tải đơn hàng…</p> : orders.length === 0 ? <p className="muted">Chưa có đơn hàng. Đơn hàng sẽ xuất hiện sau khi khách đặt từ cửa hàng.</p> : (
          <table className="admin-table admin-order-table">
            <thead>
              <tr>
                <th>Mã đơn</th>
                <th>Khách hàng</th>
                <th>Ngày tạo</th>
                <th>Sản phẩm</th>
                <th>Tổng tiền</th>
                <th>Thanh toán</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((order) => {
                const next = NEXT_STATUS[order.status];
                const waitingForPayment = next === "DELIVERED" && order.paymentStatus !== "PAID";
                return (
                <tr key={order.id}>
                  <td><strong>#{order.id}</strong></td>
                  <td>
                    <strong>{order.customerName}</strong>
                    <span className="admin-secondary-line">{order.customerPhone}</span>
                    <span className="admin-secondary-line">{order.shippingAddress}</span>
                  </td>
                  <td>{order.createdAt ? dateTime.format(new Date(order.createdAt)) : "—"}</td>
                  <td>
                    <details className="order-items-details">
                      <summary>{order.items?.length ?? 0} mặt hàng</summary>
                      {order.items?.length ? (
                        <ul>
                          {order.items.map((item) => (
                            <li key={item.id}>{item.productName} × {item.quantity} · {money.format(Number(item.unitPrice))}</li>
                          ))}
                        </ul>
                      ) : <p className="muted">Đơn chưa có chi tiết sản phẩm.</p>}
                    </details>
                  </td>
                  <td>{money.format(Number(order.totalAmount))}</td>
                  <td>
                    <span className={`status-badge ${PAYMENT_BADGE[order.paymentStatus] || "badge-muted"}`}>
                      {PAYMENT_STATUS_LABELS[order.paymentStatus] ?? "Chưa thanh toán"}
                    </span>
                  </td>
                  <td>
                    <select className="admin-status-select" aria-label={`Trạng thái đơn ${order.id}`}
                      value={statusDrafts[order.id] ?? order.status} disabled={!next || waitingForPayment || savingId !== null}
                      onChange={(event) => setStatusDrafts({ ...statusDrafts, [order.id]: event.target.value })}>
                      <option value={order.status}>{ORDER_STATUS_LABELS[order.status] ?? order.status}</option>
                      {next && <option value={next}>{order.status === "COMPLETING" ? "Gửi lại yêu cầu xuất kho" : ORDER_STATUS_LABELS[next]}</option>}
                    </select>
                    {waitingForPayment && <span className="admin-secondary-line">Cần xác nhận thanh toán</span>}
                  </td>
                  <td className="admin-row-actions">
                    {next && <button type="button" className="table-action" disabled={savingId !== null || waitingForPayment || statusDrafts[order.id] === order.status}
                      onClick={() => saveStatus(order)}>{savingId === order.id ? "Đang lưu…" : "Lưu"}</button>}
                    {canCancelOrder(order) && (
                      <button type="button" className="table-action table-action-danger" disabled={savingId !== null}
                        onClick={() => cancelOrder(order)}>Hủy đơn</button>
                    )}
                    {order.status === "DRAFT" && <button type="button" className="table-action table-action-danger"
                      disabled={savingId !== null} onClick={() => deleteOrder(order)}>Xóa đơn nháp</button>}
                  </td>
                </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}
