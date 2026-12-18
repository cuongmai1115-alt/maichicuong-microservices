import { inventoryApi } from "./api.js";

export const inventoryService = {
  async search({ productId = "", lowStock = "", threshold = 5, page = 0, size = 20 } = {}) {
    const params = { threshold, page, size };
    if (productId) params.productId = productId;
    if (lowStock !== "" && lowStock !== null && lowStock !== undefined) params.lowStock = lowStock;
    const response = await inventoryApi.get("/inventory", { params });
    return response.data;
  },

  async getByProductId(productId) {
    const response = await inventoryApi.get(`/inventory/${productId}`);
    return response.data;
  },

  async getAvailableQuantity(productId) {
    try {
      const stock = await inventoryService.getByProductId(productId);
      return stock.availableQuantity;
    } catch (error) {
      if (error.response?.status === 404) return 0;
      throw error;
    }
  },

  async getAvailability() {
    const quantityByProduct = {};
    let page = 0;
    let result;
    do {
      result = await inventoryService.search({ page, size: 100 });
      for (const stock of result.content) {
        quantityByProduct[stock.productId] = stock.availableQuantity;
      }
      page += 1;
    } while (page < result.totalPages);
    return quantityByProduct;
  },

  async importStock(data) {
    const response = await inventoryApi.post("/inventory/import", data);
    return response.data;
  },

  async exportStock(data) {
    const response = await inventoryApi.post("/inventory/export", data);
    return response.data;
  },

  async getTransactions({ productId = "", orderId = "", type = "", page = 0, size = 20 } = {}) {
    const params = { page, size };
    if (productId) params.productId = productId;
    if (orderId) params.orderId = orderId;
    if (type) params.type = type;
    const response = await inventoryApi.get("/inventory/transactions", { params });
    return response.data;
  },
};
