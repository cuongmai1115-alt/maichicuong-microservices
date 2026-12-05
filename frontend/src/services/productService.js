import { productApi } from "./api.js";

export const productService = {
  async getAll() {
    const response = await productApi.get("/products");
    return response.data;
  },

  async getById(id) {
    const response = await productApi.get(`/products/${id}`);
    return response.data;
  },

  async create(data) {
    const response = await productApi.post("/products", data);
    return response.data;
  },

  async update(id, data) {
    const response = await productApi.put(`/products/${id}`, data);
    return response.data;
  },

  async remove(id) {
    await productApi.delete(`/products/${id}`);
  },
};
