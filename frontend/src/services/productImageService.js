import { productApi } from "./api.js";

export const productImageService = {
  async getAll() {
    const response = await productApi.get("/product-images");
    return response.data;
  },
  async create(data) {
    const response = await productApi.post("/product-images", data);
    return response.data;
  },
  async update(id, data) {
    const response = await productApi.put(`/product-images/${id}`, data);
    return response.data;
  },
  async remove(id) {
    await productApi.delete(`/product-images/${id}`);
  },
};
