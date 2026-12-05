import { productApi } from "./api.js";

export const categoryService = {
  async getAll() {
    const response = await productApi.get("/categories");
    return response.data;
  },
  async create(data) {
    const response = await productApi.post("/categories", data);
    return response.data;
  },
  async update(id, data) {
    const response = await productApi.put(`/categories/${id}`, data);
    return response.data;
  },
  async remove(id) {
    await productApi.delete(`/categories/${id}`);
  },
};
