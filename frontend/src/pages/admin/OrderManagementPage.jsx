import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { orderService } from "../../services/orderService.js";

const STATUS_OPTIONS = ["PENDING", "CONFIRMED", "REJECTED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED"];
const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });
const dateTime = new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" });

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
      await orderService.update(order.id, {
        customerName: order.customerName,
        customerPhone: order.customerPhone,
        shippingAddress: order.shippingAddress,
        totalAmount: Number(order.totalAmount),
        status: statusDrafts[order.id] ?? order.status,
      });
      setNotice(`Đã cập nhật trạng thái đơn #${order.id}.`);
      await loadOrders();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không cập nhật được trạng thái đơn hàng."));
    } finally {
      setSavingId(null);
    }
  }

  async function deleteOrder(order) {
    if (!window.confirm(`Xóa đơn hàng #${order.id}?`)) return;
    setError("");
    setNotice("");
    try {
      await orderService.remove(order.id);
      setNotice(`Đã xóa đơn hàng #${order.id}.`);
      await loadOrders();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không xóa được đơn hàng."));
    }
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <span className="eyebrow">CRUD</span>
          <h1>Quản lý đơn hàng</h1>
          <p className="muted">Theo dõi đơn phát sinh từ quy trình đặt hàng và cập nhật trạng thái. Đơn mới ở PENDING, Product Service xử lý kho xong sẽ chuyển sang CONFIRMED hoặc REJECTED. Chuyển đơn đã trừ kho sang CANCELLED sẽ hoàn lại tồn kho.</p>
        </div>
        <span className="admin-count">{orders.length} đơn hàng</span>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <div className="admin-table-wrap panel">
        {loading ? <p className="muted">Đang tải đơn hàng…</p> : orders.length === 0 ? <p className="muted">Chưa có đơn hàng. Đơn hàng sẽ xuất hiện sau khi khách đặt từ cửa hàng.</p> : (
          <table className="admin-table admin-order-table">
            <thead><tr><th>Mã đơn</th><th>Khách hàng</th><th>Ngày tạo</th><th>Sản phẩm</th><th>Tổng tiền</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
            <tbody>
              {orders.map((order) => (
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
                    <select className="admin-status-select" aria-label={`Trạng thái đơn ${order.id}`}
                      value={statusDrafts[order.id] ?? order.status}
                      onChange={(event) => setStatusDrafts({ ...statusDrafts, [order.id]: event.target.value })}>
                      {!STATUS_OPTIONS.includes(order.status) && <option value={order.status}>{order.status}</option>}
                      {STATUS_OPTIONS.map((status) => <option key={status} value={status}>{status}</option>)}
                    </select>
                  </td>
                  <td className="admin-row-actions">
                    <button type="button" className="table-action" disabled={savingId === order.id}
                      onClick={() => saveStatus(order)}>{savingId === order.id ? "Đang lưu…" : "Lưu trạng thái"}</button>
                    <button type="button" className="table-action table-action-danger" onClick={() => deleteOrder(order)}>Xóa</button>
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
