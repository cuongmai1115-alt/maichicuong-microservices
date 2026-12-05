import { orderApi } from "./api.js";

export const orderService = {
  async getAll() {
    const response = await orderApi.get("/orders");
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

  async remove(id) {
    await orderApi.delete(`/orders/${id}`);
  },
};
