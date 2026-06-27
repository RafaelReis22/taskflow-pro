import axios from "axios";

// Base URL points to Next.js API Routes (BFF layer) — never to the backend directly
const API_BASE_URL = "/api";

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
  headers: {
    "Content-Type": "application/json",
  },
  withCredentials: true,  // Sends HttpOnly cookies automatically
});

// Response interceptor — global error handling
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    // Token expired: attempt refresh via BFF
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        await axios.post("/api/auth/refresh", {}, { withCredentials: true });
        return apiClient(originalRequest);
      } catch {
        // Refresh failed — redirect to login
        window.location.href = "/auth/login";
        return Promise.reject(error);
      }
    }

    // 403 — access denied
    if (error.response?.status === 403) {
      // Could dispatch a global event here for the UI to handle
    }

    return Promise.reject(error);
  }
);
