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
};
