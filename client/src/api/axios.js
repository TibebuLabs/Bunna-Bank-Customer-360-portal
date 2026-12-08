// ============================================================
// BUNNA BANK - FRONTEND API SERVICE WITH MOCK MODE
// ============================================================
// Provides Axios instance for frontend API calls.
// WHEN VITE_MOCK=true IS SET: serves local JSON mock data
// instead of calling the backend. This enables frontend
// testing without a running backend.
// ============================================================

import axios from "axios";
import {
  disableMockMode,
  enableMockMode,
  getMockData,
  isMockMode,
  mockAdapter,
} from "../mock/mockApi";

// Base URL for API calls
// Vite proxies /api to the Spring Boot backend on :8080 in development.
// In production the client and API are served from the same origin.
const apiBaseUrl = String(import.meta.env.VITE_API_URL || "/api").replace(/\/+$/, "");

const api = axios.create({
  baseURL: apiBaseUrl,
});

// ============================================================
api.enableMockMode = enableMockMode;
api.disableMockMode = disableMockMode;
api.startMockMode = enableMockMode;
api.isMockMode = isMockMode;
api.getMockData = getMockData;

// ============================================================
// REQUEST INTERCEPTOR
// Adds auth token from localStorage
// If mock mode is enabled, marks request for mock response handling
// ============================================================
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) config.headers.Authorization = `Bearer ${token}`;

  if (isMockMode()) config.adapter = mockAdapter;

  return config;
});

// ============================================================
// RESPONSE INTERCEPTOR
// If mock mode is on and request was marked, serve mock data
// Otherwise, pass through the real response
// ============================================================
api.interceptors.response.use(
  (res) => {
    return res;
  },
  (err) => {
    // Only an expired/invalid session should send the user back to login.
    if (err.response?.status === 401) {
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      if (!window.location.pathname.startsWith("/login")) {
        window.location.href = "/login";
      }
    }
    return Promise.reject(err);
  }
);

// ============================================================
// EXPORT API AND MOCK MODE HELPERS
// ============================================================
export default api;
export { disableMockMode, enableMockMode, getMockData, isMockMode };
export const startMockMode = enableMockMode;

// ============================================================
// AUTO-ENABLE MOCK MODE
// If VITE_MOCK=true environment variable is set, enable automatically
// after the first component mounts
// ============================================================
// NOTE: Do not run auto-enable at module level to avoid Vite analysis errors.
// Components (Login.jsx) handle enabling mock mode on mount.
// ============================================================