import { paymentApi } from "./api.js";

export const paymentService = {
  async search({ orderId = "", status = "", method = "", keyword = "", page = 0, size = 10 } = {}) {
    const params = { page, size };
    if (orderId) params.orderId = orderId;
    if (status) params.status = status;
    if (method) params.method = method;
    if (keyword.trim()) params.keyword = keyword.trim();
    const response = await paymentApi.get("/payments", { params });
    return response.data;
  },

  async getByOrder(orderId) {
    const response = await paymentApi.get(`/payments/order/${orderId}`);
    return response.data;
  },

  async getOrCreate(order, method) {
    const transactions = await paymentService.getByOrder(order.id);
    const existing = transactions.find((transaction) => ["PAID", "PENDING"].includes(transaction.status));
    if (existing) return existing;
    return paymentService.create({ orderId: order.id, amount: order.totalAmount, method });
  },

  async create(data) {
    const response = await paymentApi.post("/payments", data);
    return response.data;
  },

  async update(id, data) {
    const response = await paymentApi.put(`/payments/${id}`, data);
    return response.data;
  },

  async confirm(id) {
    const response = await paymentApi.put(`/payments/${id}/confirm`);
    return response.data;
  },

  async markFailed(id) {
    const response = await paymentApi.put(`/payments/${id}/fail`);
    return response.data;
  },

  async refund(id) {
    const response = await paymentApi.put(`/payments/${id}/refund`);
    return response.data;
  },

  async remove(id) {
    await paymentApi.delete(`/payments/${id}`);
  },
};
