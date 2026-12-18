import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Cart from "../../components/Cart.jsx";
import { useCart } from "../../context/CartContext.jsx";
import { apiErrorMessage } from "../../services/apiErrorMessage.js";
import { useCurrentUser } from "../../services/authService.js";
import { customerService } from "../../services/customerService.js";
import { orderService } from "../../services/orderService.js";

export default function CartPage() {
  const { items, clear } = useCart();
  const navigate = useNavigate();
  const { customerId } = useCurrentUser();

  const [customers, setCustomers] = useState([]);
  const [selectedCustomerId, setSelectedCustomerId] = useState(
    customerId ? String(customerId) : ""
  );
  const [selectedAddressId, setSelectedAddressId] = useState("");
  const [customerName, setCustomerName] = useState("");
  const [customerPhone, setCustomerPhone] = useState("");
  const [shippingAddress, setShippingAddress] = useState("");
  const [paymentMethod, setPaymentMethod] = useState("BANK_TRANSFER");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [profileError, setProfileError] = useState("");
  const [loadingProfile, setLoadingProfile] = useState(true);

  useEffect(() => {
    let active = true;
    setLoadingProfile(true);
    setProfileError("");
    const request = customerId
      ? customerService.getById(customerId).then((customer) => [customer])
      : customerService.search({ active: true, page: 0, size: 50 }).then((data) => data.content);
    request
      .then((list) => {
        if (!active) return;
        setCustomers(list);
        if (customerId) applyCustomer(list[0]);
      })
      .catch(() => { if (active) setProfileError("Không tải được hồ sơ khách hàng."); })
      .finally(() => { if (active) setLoadingProfile(false); });
    return () => { active = false; };
  }, [customerId]);

  const selectedCustomer = customers.find((c) => String(c.id) === String(selectedCustomerId));

  function applyCustomer(customer) {
    setSelectedCustomerId(String(customer.id));
    const defaultAddr = customer.addresses?.find((a) => a.isDefault) || customer.addresses?.[0];
    if (defaultAddr) {
      setSelectedAddressId(String(defaultAddr.id));
      setCustomerName(defaultAddr.receiverName || customer.fullName);
      setCustomerPhone(defaultAddr.receiverPhone || customer.phone);
      setShippingAddress(defaultAddr.addressLine || "");
    } else {
      setSelectedAddressId("");
      setCustomerName(customer.fullName || "");
      setCustomerPhone(customer.phone || "");
      setShippingAddress("");
    }
  }

  function handleCustomerChange(id) {
    if (!id) {
      setSelectedCustomerId("");
      setSelectedAddressId("");
      setCustomerName("");
      setCustomerPhone("");
      setShippingAddress("");
      return;
    }
    const found = customers.find((c) => String(c.id) === String(id));
    if (found) applyCustomer(found);
  }

  function handleAddressChange(addressId) {
    setSelectedAddressId(addressId);
    const addr = selectedCustomer?.addresses?.find((a) => String(a.id) === String(addressId));
    if (addr) {
      setCustomerName(addr.receiverName);
      setCustomerPhone(addr.receiverPhone);
      setShippingAddress(addr.addressLine);
    }
  }

  async function handleCreateOrder(event) {
    event.preventDefault();
    if (items.length === 0) {
      setError("Vui lòng chọn sản phẩm trước khi đặt hàng.");
      return;
    }

    if (![customerName, customerPhone, shippingAddress].every((value) => value.trim())) {
      setError("Nhập đầy đủ thông tin người nhận và địa chỉ giao hàng.");
      return;
    }
    setLoading(true);
    setError("");
    try {
      const payload = {
        customerId: selectedCustomerId ? Number(selectedCustomerId) : undefined,
        addressId: selectedAddressId ? Number(selectedAddressId) : undefined,
        customerName: customerName.trim(),
        customerPhone: customerPhone.trim(),
        shippingAddress: shippingAddress.trim(),
        items: items.map((item) => ({
          productId: item.productId,
          quantity: Number(item.quantity),
        })),
      };
      const order = await orderService.create(payload);
      clear();
      navigate(`/order-success?orderId=${order.id}&method=${paymentMethod}`);
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Không thể tạo đơn hàng. Hãy kiểm tra kết nối đến các service."));
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-shell cart-page">
      <div className="section-heading">
        <div>
          <h1>Thông tin đặt hàng</h1>
        </div>
        <Link className="text-link" to="/products">← Tiếp tục mua sắm</Link>
      </div>

      <div className="checkout-layout">
        <form className="checkout-form panel" onSubmit={handleCreateOrder}>
          <h2>Thông tin khách hàng &amp; nhận hàng</h2>

          {loadingProfile && <p className="muted" role="status">Đang tải hồ sơ khách hàng…</p>}
          {profileError && <p className="notice notice-error" role="alert">{profileError}</p>}
          {customers.length > 0 && !customerId && (
            <label>
              Chọn khách hàng
              <select value={selectedCustomerId} onChange={(e) => handleCustomerChange(e.target.value)}>
                <option value="">-- Nhập thông tin khách vãng lai --</option>
                {customers.map((c) => (
                  <option key={c.id} value={c.id}>#{c.id} · {c.fullName} ({c.phone})</option>
                ))}
              </select>
            </label>
          )}

          {selectedCustomer?.addresses?.length > 0 && (
            <label>
              Chọn địa chỉ nhận hàng
              <select value={selectedAddressId} onChange={(e) => handleAddressChange(e.target.value)}>
                {selectedCustomer.addresses.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.isDefault ? "[Mặc định] " : ""}{a.addressLine}
                  </option>
                ))}
              </select>
            </label>
          )}

          <label>
            Họ và tên người nhận *
            <input autoComplete="name" value={customerName} onChange={(event) => setCustomerName(event.target.value)} maxLength={150} required />
          </label>
          <label>
            Số điện thoại *
            <input type="tel" autoComplete="tel" value={customerPhone} onChange={(event) => setCustomerPhone(event.target.value)} maxLength={20} required />
          </label>
          <label>
            Địa chỉ giao hàng *
            <textarea value={shippingAddress} onChange={(event) => setShippingAddress(event.target.value)} maxLength={500} rows={3} required />
          </label>
          <label>
            Phương thức thanh toán
            <select value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
              <option value="BANK_TRANSFER">Chuyển khoản trực tuyến (BANK_TRANSFER)</option>
              <option value="COD">Thanh toán khi nhận hàng (COD)</option>
            </select>
          </label>

          {error && <div className="notice notice-error" role="alert">{error}</div>}
          <button className="button button-success button-block" disabled={loading || items.length === 0 || Boolean(customerId && (loadingProfile || profileError))}>
            {loading ? "Đang tạo đơn hàng…" : "Đặt hàng"}
          </button>
        </form>
        <Cart />
      </div>
    </section>
  );
}
