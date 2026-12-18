import { useSyncExternalStore } from "react";

const STORAGE_KEY = "shoponline_mock_user";
const AUTH_EVENT = "mock-auth-changed";

export const MOCK_USERS = [
  {
    id: 1,
    username: "admin",
    fullName: "Quản trị viên",
    role: "Admin",
    customerId: null,
  },
  {
    id: 2,
    username: "customer",
    fullName: "Nguyễn Văn An",
    role: "Client",
    customerId: 1,
  },
];

const DEFAULT_USER = MOCK_USERS[0];

export const getCurrentUser = () => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return DEFAULT_USER;
    const username = raw.startsWith("{") ? JSON.parse(raw).username : raw;
    return MOCK_USERS.find((user) => user.username === username) ?? DEFAULT_USER;
  } catch {
    // Bỏ qua nếu dữ liệu lưu trữ không hợp lệ
  }
  return DEFAULT_USER;
};

export const loginAs = (username) => {
  const found = MOCK_USERS.find((u) => u.username === username);
  if (!found) return null;
  localStorage.setItem(STORAGE_KEY, found.username);
  window.dispatchEvent(new Event(AUTH_EVENT));
  return found;
};

export const logout = () => {
  localStorage.removeItem(STORAGE_KEY);
  window.dispatchEvent(new Event(AUTH_EVENT));
};

export const isAdmin = () => getCurrentUser()?.role === "Admin";

function subscribe(listener) {
  window.addEventListener(AUTH_EVENT, listener);
  window.addEventListener("storage", listener);
  return () => {
    window.removeEventListener(AUTH_EVENT, listener);
    window.removeEventListener("storage", listener);
  };
}

export function useCurrentUser() {
  return useSyncExternalStore(subscribe, getCurrentUser);
}
