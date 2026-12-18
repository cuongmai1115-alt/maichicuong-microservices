import { customerApi } from "./api.js";

export const customerService = {
  async search({ keyword = "", active = "", page = 0, size = 10 } = {}) {
    const params = { page, size };
    if (keyword.trim()) params.keyword = keyword.trim();
    if (active !== "" && active !== null && active !== undefined) params.active = active;
    const response = await customerApi.get("/customers", { params });
    return response.data;
  },

  async getById(id) {
    const response = await customerApi.get(`/customers/${id}`);
    return response.data;
  },

  async create(data) {
    const response = await customerApi.post("/customers", data);
    return response.data;
  },

  async update(id, data) {
    const response = await customerApi.put(`/customers/${id}`, data);
    return response.data;
  },

  async remove(id) {
    await customerApi.delete(`/customers/${id}`);
  },

  async getAddresses(customerId) {
    const response = await customerApi.get(`/customers/${customerId}/addresses`);
    return response.data;
  },

  async createAddress(customerId, data) {
    const response = await customerApi.post(`/customers/${customerId}/addresses`, data);
    return response.data;
  },

  async updateAddress(addressId, data) {
    const response = await customerApi.put(`/addresses/${addressId}`, data);
    return response.data;
  },

  async setDefaultAddress(addressId) {
    const response = await customerApi.put(`/addresses/${addressId}/default`);
    return response.data;
  },

  async removeAddress(addressId) {
    await customerApi.delete(`/addresses/${addressId}`);
  },
};
