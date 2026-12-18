import { useEffect, useState } from "react";
import { Link, useLocation, useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { useCurrentUser } from "../../services/authService.js";
import { canPayOrder, ORDER_STATUS_LABELS, orderService, PAYMENT_STATUS_LABELS } from "../../services/orderService.js";
import { paymentService } from "../../services/paymentService.js";

const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

export default function OrderSuccessPage() {
  const [params, setParams] = useSearchParams();
  const { state } = useLocation();
  const orderId = params.get("orderId") || state?.order?.id;
  const method = (params.get("method") || state?.paymentMethod) === "COD" ? "COD" : "BANK_TRANSFER";
  const { customerId } = useCurrentUser();
  const [order, setOrder] = useState(null);
  const [payment, setPayment] = useState(null);
  const [loading, setLoading] = useState(Boolean(orderId));
  const [reload, setReload] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  useEffect(() => {
    if (!orderId) return;
    let active = true;
    let timer;
    setOrder(null);
    setPayment(null);
    setLoading(true);
    setError("");
    setNotice("");

    async function loadOrder(attempt = 0) {
      try {
        const result = await orderService.getById(orderId);
        if (!active) return;
        if (customerId && result.customerId !== customerId) {
          setError("Đơn hàng không thuộc tài khoản đang sử dụng.");
          return;
        }
        setOrder(result);
        if ((["PENDING", "COMPLETING"].includes(result.status) || result.paymentStatus === "REFUND_REQUESTED") && attempt < 8) {
          timer = window.setTimeout(() => loadOrder(attempt + 1), 1500);
        } else if (result.status !== "PENDING") {
          const transactions = await paymentService.getByOrder(result.id);
          if (active) {
            const current = transactions.find((item) => ["PAID", "PENDING"].includes(item.status));
            setPayment(current ?? transactions.find((item) => item.status === "REFUNDED") ?? null);
          }
        }
      } catch (error) {
        if (active) setError(apiErrorMessage(error, "Không tải được thông tin đơn hàng hoặc giao dịch."));
      } finally {
        if (active) setLoading(false);
      }
    }

    loadOrder();
    return () => { active = false; window.clearTimeout(timer); };
  }, [orderId, customerId, reload]);

  async function pay() {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      let transaction = await paymentService.getOrCreate(order, method);
      setPayment(transaction);
      if (transaction.method === "BANK_TRANSFER" && transaction.status === "PENDING") {
        transaction = await paymentService.confirm(transaction.id);
        setPayment(transaction);
      }
      setNotice(transaction.status === "PAID"
        ? "Thanh toán mô phỏng thành công."
        : "Đã ghi nhận phiếu thu. Bạn sẽ thanh toán khi nhận hàng.");
    } catch (error) {
      setError(apiErrorMessage(error, "Không thể xử lý giao dịch."));
    } finally {
      setBusy(false);
    }
  }

  const actualMethod = payment?.method ?? method;
  const paymentLabel = order && (
    ["REFUND_REQUESTED", "REFUNDED"].includes(order.paymentStatus) ? PAYMENT_STATUS_LABELS[order.paymentStatus]
      : payment?.status === "PAID" ? PAYMENT_STATUS_LABELS.PAID
      : payment?.status === "PENDING" && actualMethod === "COD" ? "Chờ thu tiền khi giao hàng"
      : PAYMENT_STATUS_LABELS[order.paymentStatus] ?? "Chưa thanh toán"
  );
  const canPay = !loading && order && canPayOrder(order)
    && (!payment || payment.status === "REFUNDED" || (payment.method === "BANK_TRANSFER" && payment.status === "PENDING"));

  return (
    <section className="page-shell success-page">
      <h1>{order ? `Đơn hàng #${order.id}` : "Kết quả đặt hàng"}</h1>
      {loading && <p className="loading-state" role="status">Đang tải đơn hàng…</p>}
      {!orderId && <p className="muted">Vào giỏ hàng để đặt đơn mới.</p>}
      {order && (
        <div className="success-summary">
          <p>Trạng thái <strong>{ORDER_STATUS_LABELS[order.status] ?? order.status}</strong></p>
          <p>Tổng tiền <strong>{money.format(Number(order.totalAmount))}</strong></p>
          {canPay && !payment ? (
            <label className="payment-choice">
              Phương thức
              <select value={method} disabled={busy} onChange={(event) =>
                setParams({ orderId, method: event.target.value }, { replace: true })}>
                <option value="BANK_TRANSFER">Chuyển khoản mô phỏng</option>
                <option value="COD">Thanh toán khi nhận hàng</option>
              </select>
            </label>
          ) : <p>Phương thức <strong>{actualMethod === "COD" ? "Thanh toán khi nhận hàng" : "Chuyển khoản mô phỏng"}</strong></p>}
          <p>Thanh toán <strong>{paymentLabel}</strong></p>
          {payment?.transactionCode && <p>Mã giao dịch <strong>{payment.transactionCode}</strong></p>}
        </div>
      )}
      {order?.status === "PENDING" && (
        <p className="notice notice-info" role="status">Đơn đã được tiếp nhận. Bạn có thể thanh toán sau khi kho xác nhận.</p>
      )}
      {order?.status === "COMPLETING" && (
        <p className="notice notice-info" role="status">Đơn đã thanh toán. Kho đang xác nhận xuất hàng.</p>
      )}
      {notice && <p className="notice notice-success" role="status">{notice}</p>}
      {error && <p className="notice notice-error" role="alert">{error}</p>}
      <div className="form-inline-actions centered-actions">
        {canPay && (
          <button type="button" className="button button-success" disabled={busy} onClick={pay}>
            {busy ? "Đang xử lý…" : actualMethod === "COD" ? "Xác nhận thanh toán khi nhận hàng" : "Thanh toán mô phỏng"}
          </button>
        )}
        {orderId && <button type="button" className="button" disabled={loading || busy} onClick={() => setReload((value) => value + 1)}>Làm mới trạng thái</button>}
        <Link className="button button-primary" to="/orders">Theo dõi đơn hàng</Link>
        <Link className="button" to="/products">Tiếp tục mua sắm</Link>
      </div>
    </section>
  );
}
