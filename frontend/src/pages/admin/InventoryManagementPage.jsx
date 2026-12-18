import { useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { inventoryService } from "../../services/inventoryService.js";
import { productService } from "../../services/productService.js";

const dateTime = new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" });

export default function InventoryManagementPage() {
  const [products, setProducts] = useState([]);
  const [inventoryPage, setInventoryPage] = useState({ content: [], totalElements: 0 });
  const [txPage, setTxPage] = useState({ content: [], totalElements: 0 });
  const [lowStockOnly, setLowStockOnly] = useState(false);
  const [loading, setLoading] = useState(true);

  const [mode, setMode] = useState("IMPORT");
  const [productId, setProductId] = useState("");
  const [quantity, setQuantity] = useState("10");
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const productMap = Object.fromEntries(products.map((p) => [p.id, p]));

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [prods, inv, txs] = await Promise.all([
        productService.getAll().catch(() => []),
        inventoryService.search({ lowStock: lowStockOnly ? true : "", threshold: 5, page: 0, size: 50 }),
        inventoryService.getTransactions({ page: 0, size: 20 }),
      ]);
      setProducts(prods);
      setInventoryPage(inv);
      setTxPage(txs);
      setError("");
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không tải được dữ liệu tồn kho."));
    } finally {
      setLoading(false);
    }
  }, [lowStockOnly]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  async function handleAdjust(event) {
    event.preventDefault();
    setSubmitting(true);
    setError("");
    setNotice("");
    try {
      const payload = {
        productId: Number(productId),
        quantity: Number(quantity),
        note: note.trim() || undefined,
      };
      if (mode === "IMPORT") {
        await inventoryService.importStock(payload);
        setNotice(`Đã nhập +${payload.quantity} cho sản phẩm #${payload.productId}.`);
      } else {
        await inventoryService.exportStock(payload);
        setNotice(`Đã xuất -${payload.quantity} cho sản phẩm #${payload.productId}.`);
      }
      setNote("");
      await loadData();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không thực hiện được phiếu kho."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="admin-content">
      <div className="admin-page-heading">
        <div>
          <span className="eyebrow">INVENTORY SERVICE · PORT 8084</span>
          <h1>Quản lý kho hàng</h1>
          <p className="muted">
            Nhập/xuất kho (gọi RestClient kiểm tra sản phẩm bên Product Service) và theo dõi tồn thực tế, đang giữ, có thể bán.
          </p>
        </div>
        <span className="admin-count">{inventoryPage.totalElements} mã tồn kho</span>
      </div>

      {notice && <div className="notice notice-success" role="status">{notice}</div>}
      {error && <div className="notice notice-error" role="alert">{error}</div>}

      <form className="panel admin-form" onSubmit={handleAdjust}>
        <h2>Lập phiếu nhập / xuất kho</h2>
        <div className="form-grid-4">
          <label>
            Loại phiếu
            <select value={mode} onChange={(e) => setMode(e.target.value)}>
              <option value="IMPORT">Nhập kho (+)</option>
              <option value="EXPORT">Xuất kho (-)</option>
            </select>
          </label>
          <label>
            Sản phẩm *
            <select value={productId} onChange={(e) => setProductId(e.target.value)} required>
              <option value="">-- Chọn sản phẩm --</option>
              {products.map((p) => (
                <option key={p.id} value={p.id}>#{p.id} · {p.name}</option>
              ))}
            </select>
          </label>
          <label>
            Số lượng *
            <input type="number" min="1" value={quantity} onChange={(e) => setQuantity(e.target.value)} required />
          </label>
          <label>
            Ghi chú
            <input value={note} onChange={(e) => setNote(e.target.value)} placeholder="Lý do nhập/xuất…" maxLength={500} />
          </label>
        </div>
        <div className="form-inline-actions">
          <button type="submit" className={`button ${mode === "IMPORT" ? "button-success" : "button-primary"}`} disabled={submitting}>
            {submitting ? "Đang xử lý…" : mode === "IMPORT" ? "Xác nhận nhập kho" : "Xác nhận xuất kho"}
          </button>
        </div>
      </form>

      <div className="panel filter-bar">
        <label className="checkbox-inline">
          <input type="checkbox" checked={lowStockOnly} onChange={(e) => setLowStockOnly(e.target.checked)} />
          Chỉ hiện sản phẩm sắp hết hàng (có thể bán ≤ 5)
        </label>
        <button type="button" className="table-action" onClick={loadData}>Làm mới</button>
      </div>

      <div className="admin-table-wrap panel">
        <h2>Tồn kho hiện tại</h2>
        {loading ? (
          <p className="muted">Đang tải tồn kho…</p>
        ) : inventoryPage.content.length === 0 ? (
          <p className="muted">Chưa có dữ liệu tồn kho.</p>
        ) : (
          <table className="admin-table">
            <thead>
              <tr>
                <th>Sản phẩm</th>
                <th>Tồn thực tế</th>
                <th>Đang giữ</th>
                <th>Có thể bán</th>
                <th>Cập nhật</th>
              </tr>
            </thead>
            <tbody>
              {inventoryPage.content.map((item) => {
                const prod = productMap[item.productId];
                const isLow = item.availableQuantity <= 5;
                return (
                  <tr key={item.id}>
                    <td>
                      <strong>#{item.productId}</strong> {prod ? `· ${prod.name}` : ""}
                    </td>
                    <td>{item.stockQuantity}</td>
                    <td>{item.reservedQuantity}</td>
                    <td>
                      <span className={`status-badge ${isLow ? "badge-danger" : "badge-success"}`}>
                        {item.availableQuantity}
                      </span>
                    </td>
                    <td>{item.updatedAt ? dateTime.format(new Date(item.updatedAt)) : "—"}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>

      <div className="admin-table-wrap panel">
        <h2>Lịch sử biến động kho gần nhất</h2>
        {txPage.content.length === 0 ? (
          <p className="muted">Chưa có giao dịch kho.</p>
        ) : (
          <table className="admin-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Loại</th>
                <th>Sản phẩm</th>
                <th>Mã đơn</th>
                <th>Số lượng</th>
                <th>Ghi chú</th>
                <th>Thời gian</th>
              </tr>
            </thead>
            <tbody>
              {txPage.content.map((tx) => (
                <tr key={tx.id}>
                  <td>#{tx.id}</td>
                  <td><span className="status-badge badge-info">{tx.type}</span></td>
                  <td>#{tx.productId} {productMap[tx.productId] ? `· ${productMap[tx.productId].name}` : ""}</td>
                  <td>{tx.orderId ? `#${tx.orderId}` : "—"}</td>
                  <td><strong>{tx.quantity}</strong></td>
                  <td>{tx.note || "—"}</td>
                  <td>{tx.createdAt ? dateTime.format(new Date(tx.createdAt)) : "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}
