import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { useCurrentUser } from "../../services/authService.js";
import { canCancelOrder, canPayOrder, ORDER_STATUS_LABELS, orderService, PAYMENT_STATUS_LABELS } from "../../services/orderService.js";

const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });
const dateTime = new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" });

export default function MyOrdersPage() {
  const { customerId } = useCurrentUser();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadOrders = useCallback(async () => {
    setLoading(true);
    try {
      const rows = await orderService.getAll({ customerId });
      const sorted = [...rows].sort((a, b) => b.id - a.id);
      setOrders(sorted);
      setError("");
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không tải được danh sách đơn hàng."));
    } finally {
      setLoading(false);
    }
  }, [customerId]);

  useEffect(() => {
    loadOrders();
  }, [loadOrders]);

  const visibleOrders = customerId ? orders.filter((order) => order.customerId === customerId) : orders;

  async function handleCancel(order) {
    if (!window.confirm(`Hủy đơn hàng #${order.id}?`)) return;
    setBusyId(order.id);
    setError("");
    setNotice("");
    try {
      const updated = await orderService.cancel(order.id);
      setOrders((rows) => rows.map((row) => row.id === updated.id ? updated : row));
      setNotice(`Đã hủy đơn hàng #${order.id}. Bạn có thể làm mới để theo dõi trạng thái hoàn tiền.`);
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không thể hủy đơn hàng."));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <section className="page-shell">
      <div className="section-heading">
        <div>
          <h1>{customerId ? "Đơn hàng của tôi" : "Theo dõi đơn hàng"}</h1>
        </div>
        <div className="form-inline-actions">
          <button type="button" className="table-action" disabled={loading || busyId !== null} onClick={loadOrders}>Làm mới</button>
          <Link className="text-link" to="/products">Mua thêm →</Link>
        </div>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <div className="panel admin-table-wrap">
        {loading ? (
          <p className="muted" role="status">Đang tải đơn hàng…</p>
        ) : visibleOrders.length === 0 ? (
          !error && <p className="muted">Chưa có đơn hàng nào.</p>
        ) : (
          <table className="admin-table">
            <thead>
              <tr>
                <th>Mã đơn</th>
                <th>Người nhận</th>
                <th>Sản phẩm</th>
                <th>Tổng tiền</th>
                <th>Trạng thái</th>
                <th>Thanh toán</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {visibleOrders.map((order) => (
                <tr key={order.id}>
                  <td>
                    <Link className="text-link" to={`/order-success?orderId=${order.id}`}>#{order.id}</Link>
                    <span className="admin-secondary-line">
                      {order.createdAt ? dateTime.format(new Date(order.createdAt)) : "—"}
                    </span>
                  </td>
                  <td>
                    <strong>{order.customerName}</strong>
                    <span className="admin-secondary-line">{order.customerPhone}</span>
                    <span className="admin-secondary-line">{order.shippingAddress}</span>
                  </td>
                  <td>
                    {order.items?.length ? (
                      <ul className="compact-list">
                        {order.items.map((item) => (
                          <li key={item.id}>{item.productName} × {item.quantity}</li>
                        ))}
                      </ul>
                    ) : "—"}
                  </td>
                  <td><strong>{money.format(Number(order.totalAmount))}</strong></td>
                  <td><span className="status-badge badge-info">{ORDER_STATUS_LABELS[order.status] ?? order.status}</span></td>
                  <td>
                    <span className={`status-badge ${order.paymentStatus === "PAID" ? "badge-success" : "badge-warning"}`}>
                      {PAYMENT_STATUS_LABELS[order.paymentStatus] ?? "Chưa thanh toán"}
                    </span>
                  </td>
                  <td className="admin-row-actions">
                    {canPayOrder(order) && (
                      <Link className="table-action" to={`/order-success?orderId=${order.id}`}>Xem thanh toán</Link>
                    )}
                    {canCancelOrder(order) && (
                      <button type="button" className="table-action table-action-danger" disabled={busyId !== null}
                        onClick={() => handleCancel(order)}>
                        Hủy đơn
                      </button>
                    )}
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
