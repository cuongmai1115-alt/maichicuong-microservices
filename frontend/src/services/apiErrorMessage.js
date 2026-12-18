export function apiErrorMessage(error, fallback = "Có lỗi xảy ra. Vui lòng thử lại.") {
  const data = error?.response?.data;
  const fieldErrors = Object.values(data?.errors || {}).filter((value) => typeof value === "string");
  if (fieldErrors.length) return [...new Set(fieldErrors)].join(" · ");
  if (typeof data?.message === "string" && data.message) return data.message;
  if (typeof data?.detail === "string" && data.detail) return data.detail;
  return fallback;
}
