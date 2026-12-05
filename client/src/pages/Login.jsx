import React, { useState, useEffect } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  HiEnvelope,
  HiLockClosed,
  HiEye,
  HiEyeSlash,
  HiArrowRight,
  HiBuildingLibrary,
  HiSparkles,
} from "react-icons/hi2";

import api from "../api/axios";

// Demo roles configuration
const DEMO_ROLES = [
  { role: "SUPER_ADMIN", label: "Super Admin", desc: "Everything", color: "from-amber-500 to-amber-700" },
  { role: "BRANCH_MANAGER", label: "Branch Manager", desc: "Approvals", color: "from-orange-500 to-amber-700" },
  { role: "OFFICER", label: "Officer", desc: "Customer service", color: "from-emerald-500 to-teal-700" },
  { role: "TELLER", label: "Teller", desc: "Branch counter", color: "from-sky-500 to-blue-700" },
  { role: "COMPLIANCE", label: "Compliance", desc: "Audit & reports", color: "from-violet-500 to-purple-700" },
  { role: "IT_ADMIN", label: "IT Admin", desc: "Users & systems", color: "from-slate-500 to-slate-700" },
];

const LoginPage = () => {
  const navigate = useNavigate();
  const [showPassword, setShowPassword] = useState(false);
  const [formData, setFormData] = useState({ username: "", password: "" });
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [demoLoading, setDemoLoading] = useState("");
  const [showTraditionalLogin, setShowTraditionalLogin] = useState(true);

  // Initialize mock mode on component mount
  useEffect(() => {
    if (import.meta.env.VITE_MOCK !== "true") return;
    api.enableMockMode().catch((error) => {
      setErrors({ general: `Could not start mock mode: ${error.message}` });
    });
  }, []);

  // Handle form field changes
  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    if (errors[name]) setErrors((prev) => ({ ...prev, [name]: "" }));
  };

  // Validation logic
  const validate = () => {
    const errs = {};
    if (!formData.username.trim()) errs.username = "Username is required";
    if (!formData.password) errs.password = "Password is required";
    return errs;
  };

  // Persist session data (login success)
  const persistSession = (data) => {
    if (!data?.token || !data?.user) {
      throw new Error("Unexpected response from the server - missing token or user");
    }
    localStorage.setItem("token", data.token);
    localStorage.setItem("user", JSON.stringify(data.user));
    navigate("/dashboard");
  };

  const ensureMockMode = (forceLocalMock = false) => {
    if ((forceLocalMock || import.meta.env.VITE_MOCK === "true") && !api.isMockMode()) {
      return api.enableMockMode();
    }
    return Promise.resolve();
  };

  // Handle traditional login (username/password form)
  const handleSubmit = async (e) => {
    e.preventDefault();
    const errs = validate();
    if (Object.keys(errs).length > 0) return setErrors(errs);
    setLoading(true);
    setErrors({});
    try {
      await ensureMockMode();
      const { data } = await api.post("/auth/login", {
          username: formData.username.trim(),
          password: formData.password,
      });
      persistSession(data);
    } catch (err) {
      if (err.response?.status === 401) {
        setErrors({ general: err.response.data?.message || "Invalid username or password" });
      } else if (err.code === "ERR_NETWORK" || err.message?.includes("Failed to fetch")) {
        setErrors({
          general:
            "Cannot reach the API. Make sure the Spring Boot backend is running on port 8080.",
        });
      } else {
        console.error("Login failed.", err);
        setErrors({ general: err.response?.data?.message || err.message || "An unexpected error occurred. Please try again." });
      }
    } finally {
      setLoading(false);
    }
  };

  // Handle demo login (one-click role selection)
  const demoLogin = async (role) => {
    setDemoLoading(role);
    setErrors({});
    try {
      await ensureMockMode(import.meta.env.DEV);
      const { data } = await api.post("/auth-demo-login", { role });
      if (!data?.token || !data?.user) {
        setErrors({ general: "Invalid demo login response from server" });
        return;
      }
      persistSession(data);
    } catch (err) {
      if (err.code === "ERR_NETWORK" || err.message?.includes("Failed to fetch")) {
        setErrors({
          general:
            "Cannot reach the API. Make sure the Spring Boot backend is running on port 8080.",
        });
      } else {
        console.error("Demo login failed.", err);
        setErrors({ general: err.response?.data?.message || err.message || "An unexpected error occurred. Please try again." });
      }
    } finally {
      setDemoLoading("");
    }
  };

  // Toggle between traditional and demo login views
  const toggleLoginMode = (mode) => {
    setShowTraditionalLogin(mode === "traditional");
  };

  return (
    <div className="min-h-screen flex bg-[#fdf8f5]">
      {/* Left Panel - Brand/Info Section */}
      <div className="hidden lg:flex lg:w-2/5 bg-gradient-to-br from-[#3d1209] to-[#2d0d07] flex-col items-center justify-center p-12 text-white">
        <div className="flex flex-col items-center text-center">
          <div className="w-20 h-20 bg-gradient-to-br from-amber-400 to-amber-600 rounded-2xl flex items-center justify-center mb-6 shadow-xl">
            <HiBuildingLibrary className="text-white text-3xl w-10 h-10" />
          </div>
          <h1 className="text-4xl font-bold bg-gradient-to-r from-amber-300 to-amber-100 bg-clip-text text-transparent mb-2">
            Bunna Bank
          </h1>
          <p className="text-amber-200/80 text-sm">Customer 360 — Staff Portal</p>

          <div className="mt-10 space-y-3 w-full max-w-xs">
            {[
              "Customer 360 lookup",
              "Role-based access control",
              "Account unlock workflow",
              "SMS management & audit trail",
            ].map((f) => (
              <div key={f} className="flex items-center gap-3 bg-white/10 rounded-xl px-4 py-3">
                <div className="w-2 h-2 rounded-full bg-amber-400 flex-shrink-0" />
                <span className="text-sm text-amber-100">{f}</span>
              </div>
            ))}
          </div>

          <div className="mt-8 bg-white/10 rounded-xl px-4 py-3 w-full max-w-xs text-left">
            <p className="text-amber-300 text-xs font-semibold mb-1">
              Demo credentials
            </p>
            <p className="text-amber-100/80 text-xs">
              Username: <span className="font-mono text-white">admin</span>
            </p>
            <p className="text-amber-100/80 text-xs">
              Password: <span className="font-mono text-white">Admin@123</span>
            </p>
            <p className="text-amber-100/70 text-[11px] mt-2">
              Or use one-click demo access on the right — no password needed.
            </p>
          </div>
        </div>
      </div>

      {/* Right Panel - Login Form / Demo Buttons */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-8">
        <div className="w-full max-w-md">
          {/* Show traditional login form or demo buttons based on state */}
          {showTraditionalLogin ? (
            <TraditionalLoginForm
              handleSubmit={handleSubmit}
              handleChange={handleChange}
              formData={formData}
              showPassword={showPassword}
              setShowPassword={setShowPassword}
              loading={loading}
              errors={errors}
              toggleLoginMode={toggleLoginMode}
            />
          ) : (
            <DemoLoginButtons
              demoLogin={demoLogin}
              DEMO_ROLES={DEMO_ROLES}
              demoLoading={demoLoading}
              errors={errors}
              toggleLoginMode={toggleLoginMode}
            />
          )}

          {/* Credentials info at bottom */}
          <div className="mt-4 flex items-start gap-2 rounded-xl bg-amber-50 border border-amber-200 px-3 py-2.5 text-[11px] text-amber-800">
            <HiSparkles className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
            <span>
              Demo data is seeded automatically. Every seeded customer, transaction,
              unlock request and SMS is safe to explore.
            </span>
          </div>

          <p className="text-center text-sm text-gray-500 mt-6">
            Don{"'"}t have an account?{" "}
            <Link to="/register" className="text-[#3d1209] font-semibold hover:text-amber-700 transition-colors">
              Register
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
};

// Traditional login form component
const TraditionalLoginForm = ({
  handleSubmit,
  handleChange,
  formData,
  showPassword,
  setShowPassword,
  loading,
  errors,
  toggleLoginMode,
}) => {
  return (
    <>
      <form onSubmit={handleSubmit} className="space-y-5">
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1.5">
          Username
        </label>
        <div className="relative">
          <HiEnvelope className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
          <input
            type="text"
            name="username"
            value={formData.username}
            onChange={handleChange}
            placeholder="e.g. admin"
            className={`w-full pl-9 pr-4 py-3 rounded-xl border-2 text-sm transition-colors focus:outline-none focus:ring-2 focus:ring-[#3d1209]/20 ${errors.username ? "border-red-400 bg-red-50" : "border-gray-200 focus:border-[#3d1209]"}`}
          />
          {errors.username && <p className="mt-1 text-xs text-red-600">{errors.username}</p>}
        </div>
      </div>

      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1.5">
          Password
        </label>
        <div className="relative">
          <HiLockClosed className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
          <input
            type={showPassword ? "text" : "password"}
            name="password"
            value={formData.password}
            onChange={handleChange}
            placeholder="Enter your password"
            className={`w-full pl-9 pr-10 py-3 rounded-xl border-2 text-sm transition-colors focus:outline-none focus:ring-2 focus:ring-[#3d1209]/20 ${errors.password ? "border-red-400 bg-red-50" : "border-gray-200 focus:border-[#3d1209]"}`}
            />
          <button
            type="button"
            onClick={() => setShowPassword(!showPassword)}
            className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-[#3d1209] transition-colors"
          >
            {showPassword ? <HiEyeSlash className="w-3 h-3" /> : <HiEye className="w-3 h-3" />}
          </button>
          {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password}</p>}
        </div>
      </div>

      <button
        type="submit"
        disabled={loading}
        className="w-full bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-3 rounded-xl transition-colors flex items-center justify-center gap-2 disabled:opacity-60 disabled:cursor-not-allowed">
        {loading
          ? <><div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />Signing in...</>
          : <>Sign In <HiArrowRight className="w-4 h-4" /></>}
      </button>
      </form>
      <p className="mt-3 text-center text-sm text-gray-500">
        Prefer a quick walkthrough?{" "}
        <button
          type="button"
          onClick={() => toggleLoginMode("demo")}
          className="text-[#3d1209] font-semibold hover:text-amber-700 transition-colors"
        >
          Choose a demo role
        </button>
      </p>
    </>
  );
};

// Demo login buttons component
export const DemoLoginButtons = ({
  demoLogin,
  DEMO_ROLES,
  demoLoading,
  errors,
  toggleLoginMode,
}) => {
  return (
    <>
      {errors.general && (
        <p role="alert" className="mb-3 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
          {errors.general}
        </p>
      )}
      <div className="grid grid-cols-2 gap-2.5">
        {DEMO_ROLES.map(({ role, label, desc, color }) => (
          <button
            key={role}
            type="button"
            onClick={() => demoLogin(role)}
            disabled={!!demoLoading}
            className="group flex items-center gap-2.5 rounded-xl border border-gray-200 bg-white px-3 py-2.5 text-left transition-all hover:border-amber-300 hover:shadow-md disabled:opacity-60"
          >
            <span
              className={`w-8 h-8 rounded-lg bg-gradient-to-br ${color} flex items-center justify-center flex-shrink-0`}
            >
              {demoLoading === role
                ? <div
                    className="w-3.5 h-3.5 border-2 border-white/40 border-t-white rounded-full animate-spin"
                  />
                : <HiEnvelope className="w-4 h-4 text-white" />}
            </span>
            <span className="min-w-0">
              <span className="block text-xs font-semibold text-gray-800 truncate">
                {label}
              </span>
              <span className="block text-[10px] text-gray-400 truncate">{desc}</span>
            </span>
          </button>
        ))}
      </div>

      {/* Toggle link to switch between login modes */}
      <div
        className="mt-4 flex items-center gap-2 rounded-xl bg-amber-50 border border-amber-200 px-3 py-2.5 text-[11px] text-amber-800"
      >
        <HiSparkles className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
        <span>
          Click a role for one-click demo login. The mock profile and permissions load locally.
        </span>
      </div>

      <p className="mt-3 text-center text-sm text-gray-500">
        <button
          type="button"
          onClick={() => toggleLoginMode("traditional")}
          className="text-[#3d1209] font-semibold hover:text-amber-700 transition-colors">
          Use username and password instead
        </button>
      </p>
    </>
  );
};

export default LoginPage;