import axios from "axios";

// Base URL for API calls
// Vite proxies /api to the Spring Boot backend on :8080 in development.
// In production the client and API are served from the same origin.
const api = axios.create({
  baseURL: "/api",
});

// Request interceptor - adds auth token
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// Response interceptor - handles auth errors
api.interceptors.response.use(
  (res) => res,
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

export default api;