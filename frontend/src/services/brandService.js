import { productApi } from "./api.js";

export const brandService = {
  async getAll() {
    const response = await productApi.get("/brands");
    return response.data;
  },
  async create(data) {
    const response = await productApi.post("/brands", data);
    return response.data;
  },
  async update(id, data) {
    const response = await productApi.put(`/brands/${id}`, data);
    return response.data;
  },
  async remove(id) {
    await productApi.delete(`/brands/${id}`);
  },
};
