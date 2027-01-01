import axios from "axios";

const timeout = Number(import.meta.env.VITE_API_TIMEOUT_MS);
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "/",
  timeout: Number.isFinite(timeout) && timeout > 0 ? timeout : 15000,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token && !config.url.startsWith("/api/auth/")) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(undefined, (error) => {
  if (error.response?.status === 401 && !error.config.url.startsWith("/api/auth/")) {
    localStorage.removeItem("token");
    localStorage.removeItem("role");
    window.location.replace("/login");
  }
  return Promise.reject(error);
});

export default api;
