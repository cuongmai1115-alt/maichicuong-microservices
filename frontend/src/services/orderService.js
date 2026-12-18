import { orderApi } from "./api.js";

export const ORDER_STATUS_LABELS = {
  DRAFT: "Đơn nháp",
  PENDING: "Chờ xác nhận kho",
  CONFIRMED: "Đã xác nhận",
  REJECTED: "Không đủ tồn kho",
  PROCESSING: "Đang xử lý",
  SHIPPED: "Đang giao",
  COMPLETING: "Đang chốt xuất kho",
  DELIVERED: "Đã hoàn thành",
  CANCELLED: "Đã hủy",
};

export const PAYMENT_STATUS_LABELS = {
  UNPAID: "Chưa thanh toán",
  PAID: "Đã thanh toán",
  REFUND_REQUESTED: "Đang hoàn tiền",
  REFUNDED: "Đã hoàn tiền",
};

export function canPayOrder(order) {
  return ["CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED"].includes(order.status)
    && !["PAID", "REFUND_REQUESTED", "REFUNDED"].includes(order.paymentStatus)
    && Number(order.totalAmount) > 0;
}

export function canCancelOrder(order) {
  return ["PENDING", "CONFIRMED", "PROCESSING", "SHIPPED"].includes(order.status);
}

export const orderService = {
  async getAll({ customerId } = {}) {
    const response = await orderApi.get("/orders", { params: { customerId } });
    return response.data;
  },

  async getById(id) {
    const response = await orderApi.get(`/orders/${id}`);
    return response.data;
  },

  async create(data) {
    const response = await orderApi.post("/orders", data);
    return response.data;
  },

  async update(id, data) {
    const response = await orderApi.put(`/orders/${id}`, data);
    return response.data;
  },

  async cancel(id) {
    const response = await orderApi.put(`/orders/${id}/cancel`);
    return response.data;
  },

  async remove(id) {
    await orderApi.delete(`/orders/${id}`);
  },
};
