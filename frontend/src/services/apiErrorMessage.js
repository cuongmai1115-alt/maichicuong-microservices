export function apiErrorMessage(error, fallback = "Có lỗi xảy ra. Vui lòng thử lại.") {
  const data = error.response?.data;
  if (data?.message) return data.message;
  if (data?.detail) return data.detail;
  if (data?.errors) return Object.values(data.errors).filter(Boolean).join("; ");
  return fallback;
}
