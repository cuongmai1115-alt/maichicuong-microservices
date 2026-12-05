import { orderApi } from "./api.js";

export const orderService = {
  async create(data) {
    const response = await orderApi.post("/orders", data);
    return response.data;
  },
};
