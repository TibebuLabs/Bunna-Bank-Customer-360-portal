import { useState, useEffect, useRef } from "react";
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

// Cache for dynamically imported API module
let api = null;
let supabaseClient = null;
let apiInitPromise = null;

const initApi = async () => {
  if (api) return { api, supabaseClient };
  if (!apiInitPromise) {
    apiInitPromise = import("../api/axios")
      .then((apiModule) => {
        api = apiModule.default;
        supabaseClient = apiModule.supabaseClient;
        return { api, supabaseClient };
      })
      .catch((e) => {
        console.warn("Could not initialize API module:", e.message);
        apiInitPromise = null;
        return { api: null, supabaseClient: null };
      });
  }
  return apiInitPromise;
};

// Trigger initial load safely
initApi();

const DEMO_ROLES = [
  { role: "SUPER_ADMIN", label: "Super Admin", desc: "Everything", color: "from-amber-500 to-amber-700" },
  { role: "BRANCH_MANAGER", label: "Branch Manager", desc: "Approvals", color: "from-orange-500 to-amber-700" },
  { role: "OFFICER", label: "Officer", desc: "Customer service", color: "from-emerald-500 to-teal-700" },
  { role: "TELLER", label: "Teller", desc: "Branch counter", color: "from-sky-500 to-blue-700" },
  { role: "COMPLIANCE", label: "Compliance", desc: "Audit & reports", color: "from-violet-500 to-purple-700" },
  { role: "IT_ADMIN", label: "IT Admin", desc: "Users & systems", color: "from-slate-500 to-slate-700" },
];

const DEMO_PASSWORDS = {
  admin: "Admin@123",
  "demo.supervisor": "Demo@123",
  "demo.manager": "Demo@123",
  "demo.officer": "Demo@123",
  "demo.teller": "Demo@123",
  "demo.compliance": "Demo@123",
  "demo.it": "Demo@123",
};

const ROLE_TO_DEMO_USER = {
  SUPER_ADMIN: "demo.supervisor",
  BRANCH_MANAGER: "demo.manager",
  OFFICER: "demo.officer",
  TELLER: "demo.teller",
  COMPLIANCE: "demo.compliance",
  IT_ADMIN: "demo.it",
};

// ---------------------------------------------------------------------------
// LoginPage Component
// ---------------------------------------------------------------------------
const LoginPage = () => {
  const navigate = useNavigate();
  const fileInputRef = useRef(null);

  const [showPassword, setShowPassword] = useState(false);
  const [formData, setFormData] = useState({ username: "", password: "" });
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [demoLoading, setDemoLoading] = useState("");
  const [showTraditionalLogin, setShowTraditionalLogin] = useState(true);
  const [importingExcel, setImportingExcel] = useState(false);
  const [excelImportErrors, setExcelImportErrors] = useState("");
  const [excelSuccessMsg, setExcelSuccessMsg] = useState("");

  useEffect(() => {
    let active = true;

    const setupMode = async () => {
      const { api: loadedApi } = await initApi();
      if (!active || !loadedApi) return;

      if (import.meta.env.VITE_MOCK === "true") {
        setTimeout(async () => {
          if (!active) return;
          try {
            if (loadedApi.enableMockMode) {
              await loadedApi.enableMockMode();
              window.__MOCK_ENABLED__ = true;
              console.log("Mock mode activated for frontend testing");
            }
          } catch (e) {
            console.warn("Failed to start mock mode:", e.message);
          }
        }, 500);
      } else if (import.meta.env.VITE_SUPABASE === "true") {
        try {
          if (loadedApi.enableSupabaseMode) {
            await loadedApi.enableSupabaseMode();
            window.__SUPPABASE_ENABLED__ = true;
            console.log("Supabase mode activated for frontend testing");
          }
        } catch (e) {
          console.warn("Failed to start Supabase mode:", e.message);
          if (loadedApi.enableMockMode) {
            await loadedApi.enableMockMode();
            window.__MOCK_ENABLED__ = true;
            console.log("Fell back to mock mode after Supabase failure");
          }
        }
      }
    };

    setupMode();
    return () => {
      active = false;
    };
  }, []);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    if (errors[name] || errors.general) {
      setErrors((prev) => ({ ...prev, [name]: "", general: "" }));
    }
  };

  const validate = () => {
    const errs = {};
    if (!formData.username.trim()) errs.username = "Username is required";
    if (!formData.password) errs.password = "Password is required";
    return errs;
  };

  const persistSession = (data) => {
    if (!data?.token || !data?.user) {
      throw new Error("Unexpected response from the server - missing token or user");
    }
    localStorage.setItem("token", data.token);
    localStorage.setItem("user", JSON.stringify(data.user));
    navigate("/dashboard");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const errs = validate();
    if (Object.keys(errs).length > 0) {
      return setErrors(errs);
    }

    setLoading(true);
    setErrors({});

    try {
      const { api: loadedApi, supabaseClient: loadedSupabase } = await initApi();
      const isMock = import.meta.env.VITE_MOCK === "true";
      const isSupa = import.meta.env.VITE_SUPABASE === "true";

      if (loadedApi) {
        if (isMock && loadedApi.enableMockMode) {
          await loadedApi.enableMockMode();
        } else if (isSupa && loadedApi.enableSupabaseMode) {
          await loadedApi.enableSupabaseMode();
        }
      }

      if (isMock) {
        const cleanUsername = formData.username.trim();
        const users = loadedApi?.getMockData ? loadedApi.getMockData("users") || [] : [];
        const user = users.find((item) => item.username === cleanUsername && item.isActive !== false);

        if (!user || DEMO_PASSWORDS[cleanUsername] !== formData.password) {
          setErrors({ general: "Invalid username or password" });
          return;
        }

        persistSession({
          token: `mock-token-${user.username}`,
          user,
        });
      } else if (isSupa) {
        if (!loadedSupabase?.auth?.signInWithPassword) {
          setErrors({ general: "Supabase client is not initialized." });
          return;
        }

        const { data, error } = await loadedSupabase.auth.signInWithPassword({
          email: `${formData.username.trim()}@bunna.bank`,
          password: formData.password,
        });

        if (error) {
          setErrors({ general: error.message || "Invalid username or password" });
          return;
        }

        persistSession({
          token: data.session?.access_token || data.access_token,
          user: data.user,
        });
      } else {
        const res = await fetch("/api/auth/login", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            username: formData.username.trim(),
            password: formData.password,
          }),
        });

        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
          setErrors({ general: data.message || "Invalid username or password" });
          return;
        }
        persistSession(data);
      }
    } catch (err) {
      if (
        err?.name === "TypeError" ||
        err?.type === "fetch" ||
        err?.message?.toLowerCase().includes("fetch") ||
        err?.message?.toLowerCase().includes("network")
      ) {
        setErrors({
          general: "Cannot reach the API. Make sure the backend server is running.",
        });
      } else {
        setErrors({ general: err?.message || "An unexpected error occurred. Please try again." });
      }
    } finally {
      setLoading(false);
    }
  };

  const demoLogin = async (role) => {
    setDemoLoading(role);
    setErrors({});

    try {
      const { api: loadedApi } = await initApi();
      const isMock = import.meta.env.VITE_MOCK === "true";

      if (loadedApi?.enableMockMode && isMock) {
        await loadedApi.enableMockMode();
      }

      if (isMock) {
        const username = ROLE_TO_DEMO_USER[role];
        if (!username) {
          setErrors({ general: `No mock user configured for role ${role}` });
          return;
        }

        const users = loadedApi?.getMockData ? loadedApi.getMockData("users") || [] : [];
        const user = users.find((item) => item.username === username && item.isActive !== false);

        if (!user) {
          setErrors({ general: `No mock user found for role ${role}` });
          return;
        }

        persistSession({
          token: `mock-token-${user.username}`,
          user,
        });
      } else {
        const res = await fetch("/api/auth-demo-login", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ role }),
        });

        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
          setErrors({ general: data.message || "Could not start the demo session" });
          return;
        }

        persistSession(data);
      }
    } catch (err) {
      if (
        err?.name === "TypeError" ||
        err?.type === "fetch" ||
        err?.message?.toLowerCase().includes("fetch")
      ) {
        setErrors({
          general: "Cannot reach the API. Make sure the backend is running on port 8080.",
        });
      } else {
        setErrors({ general: err?.message || "An unexpected error occurred. Please try again." });
      }
    } finally {
      setDemoLoading("");
    }
  };

  const toggleLoginMode = (mode) => {
    setErrors({});
    setShowTraditionalLogin(mode === "traditional");
  };

  const handleExcelImport = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;

    setImportingExcel(true);
    setExcelImportErrors("");
    setExcelSuccessMsg("");

    try {
      const { api: loadedApi } = await initApi();
      if (!loadedApi?.parseExcelFile || !loadedApi?.importDataFromExcel) {
        throw new Error("Excel import helpers are not available on the API module.");
      }

      const parsedData = await loadedApi.parseExcelFile(file);
      const target = import.meta.env.VITE_SUPABASE === "true" ? "supabase" : "mock";
      const success = await loadedApi.importDataFromExcel(parsedData, target);

      if (success) {
        setExcelSuccessMsg(
          `Excel file imported successfully! ${parsedData.users?.length || 0} users, ${
            parsedData.accounts?.length || 0
          } accounts, ${parsedData.smsMessages?.length || 0} SMS, ${
            parsedData.alerts?.length || 0
          } alerts.`
        );
      } else {
        setExcelImportErrors("Failed to import Excel data. Check console for details.");
      }
    } catch (err) {
      console.error("Excel import error:", err);
      setExcelImportErrors(`Import failed: ${err?.message || "Unknown error"}`);
    } finally {
      setImportingExcel(false);
      e.target.value = "";
    }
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
            ].map((feature) => (
              <div key={feature} className="flex items-center gap-3 bg-white/10 rounded-xl px-4 py-3">
                <div className="w-2 h-2 rounded-full bg-amber-400 flex-shrink-0" />
                <span className="text-sm text-amber-100">{feature}</span>
              </div>
            ))}
          </div>

          <div className="mt-8 bg-white/10 rounded-xl px-4 py-3 w-full max-w-xs text-left">
            <p className="text-amber-300 text-xs font-semibold mb-1">Demo credentials</p>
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

      {/* Right Panel - Login Form / Demo Buttons / Import */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-8">
        <div className="w-full max-w-md">
          {errors.general && (
            <div className="mb-4 p-3 rounded-xl bg-red-50 border border-red-200 text-sm text-red-700">
              {errors.general}
            </div>
          )}

          {showTraditionalLogin ? (
            <>
              <TraditionalLoginForm
                handleSubmit={handleSubmit}
                handleChange={handleChange}
                formData={formData}
                errors={errors}
                loading={loading}
                showPassword={showPassword}
                setShowPassword={setShowPassword}
              />
              <p className="mt-3 text-center text-sm text-gray-500">
                <button
                  type="button"
                  onClick={() => toggleLoginMode("demo")}
                  className="text-[#3d1209] font-semibold hover:text-amber-700 transition-colors"
                >
                  Skip form &amp; use demo roles
                </button>
              </p>
            </>
          ) : (
            <DemoLoginButtons
              demoLogin={demoLogin}
              DEMO_ROLES={DEMO_ROLES}
              demoLoading={demoLoading}
              toggleLoginMode={toggleLoginMode}
            />
          )}

          {/* Excel Import Section */}
          <div className="mt-6 p-4 rounded-xl bg-amber-50 border border-amber-200 mb-4">
            <div className="flex items-center gap-2 mb-2">
              <HiSparkles className="w-5 h-5 text-amber-600" />
              <span className="text-sm font-medium text-amber-800">Import Data from Excel</span>
            </div>
            <p className="text-xs text-amber-600 mb-3">
              Supports: Users, Accounts, SMS, Alerts, Branches (Finacle format)
            </p>
            <input
              ref={fileInputRef}
              type="file"
              accept=".xlsx,.xls"
              onChange={handleExcelImport}
              className="hidden"
            />
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="px-4 py-2 text-sm font-medium bg-amber-100 text-amber-800 rounded-xl hover:bg-amber-200 transition-colors disabled:opacity-60"
              disabled={importingExcel}
            >
              {importingExcel ? "Importing..." : "Browse File"}
            </button>
          </div>

          {importingExcel && (
            <p className="text-sm text-amber-800 mb-2">Parsing Excel file...</p>
          )}
          {excelSuccessMsg && (
            <div className="mt-2 p-2.5 rounded-xl bg-emerald-50 border border-emerald-200 text-sm text-emerald-800">
              {excelSuccessMsg}
            </div>
          )}
          {excelImportErrors && (
            <div className="mt-2 p-2.5 rounded-xl bg-red-50 border border-red-200 text-sm text-red-700">
              {excelImportErrors}
            </div>
          )}

          {/* Credentials info at bottom */}
          <div className="mt-4 flex items-start gap-2 rounded-xl bg-amber-50 border border-amber-200 px-3 py-2.5 text-[11px] text-amber-800">
            <HiSparkles className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
            <span>
              Demo data is seeded automatically. Every seeded customer, transaction, unlock request
              and SMS is safe to explore.
            </span>
          </div>

          <p className="text-center text-sm text-gray-500 mt-6">
            Don&apos;t have an account?{" "}
            <Link
              to="/register"
              className="text-[#3d1209] font-semibold hover:text-amber-700 transition-colors"
            >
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
  errors,
  loading,
  showPassword,
  setShowPassword,
}) => {
  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1.5">Username</label>
        <div className="relative">
          <HiEnvelope className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
          <input
            type="text"
            name="username"
            value={formData.username}
            onChange={handleChange}
            placeholder="e.g. admin"
            className={`w-full pl-9 pr-4 py-3 rounded-xl border-2 text-sm transition-colors focus:outline-none focus:ring-2 focus:ring-[#3d1209]/20 ${
              errors.username ? "border-red-400 bg-red-50" : "border-gray-200 focus:border-[#3d1209]"
            }`}
          />
        </div>
        {errors.username && <p className="mt-1 text-xs text-red-600">{errors.username}</p>}
      </div>

      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1.5">Password</label>
        <div className="relative">
          <HiLockClosed className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
          <input
            type={showPassword ? "text" : "password"}
            name="password"
            value={formData.password}
            onChange={handleChange}
            placeholder="Enter your password"
            className={`w-full pl-9 pr-10 py-3 rounded-xl border-2 text-sm transition-colors focus:outline-none focus:ring-2 focus:ring-[#3d1209]/20 ${
              errors.password ? "border-red-400 bg-red-50" : "border-gray-200 focus:border-[#3d1209]"
            }`}
          />
          <button
            type="button"
            onClick={() => setShowPassword((prev) => !prev)}
            className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-[#3d1209] transition-colors"
            aria-label={showPassword ? "Hide password" : "Show password"}
          >
            {showPassword ? <HiEyeSlash className="w-4 h-4" /> : <HiEye className="w-4 h-4" />}
          </button>
        </div>
        {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password}</p>}
      </div>

      <button
        type="submit"
        disabled={loading}
        className="w-full bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-3 rounded-xl transition-colors flex items-center justify-center gap-2 disabled:opacity-60 disabled:cursor-not-allowed"
      >
        {loading ? (
          <>
            <div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
            Signing in...
          </>
        ) : (
          <>
            Sign In <HiArrowRight className="w-4 h-4" />
          </>
        )}
      </button>
    </form>
  );
};

// Demo login buttons component
const DemoLoginButtons = ({ demoLogin, DEMO_ROLES, demoLoading, toggleLoginMode }) => {
  return (
    <>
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
              {demoLoading === role ? (
                <div className="w-3.5 h-3.5 border-2 border-white/40 border-t-white rounded-full animate-spin" />
              ) : (
                <HiEnvelope className="w-4 h-4 text-white" />
              )}
            </span>
            <span className="min-w-0">
              <span className="block text-xs font-semibold text-gray-800 truncate">{label}</span>
              <span className="block text-[10px] text-gray-400 truncate">{desc}</span>
            </span>
          </button>
        ))}
      </div>

      <div className="mt-4 flex items-center gap-2 rounded-xl bg-amber-50 border border-amber-200 px-3 py-2.5 text-[11px] text-amber-800">
        <HiSparkles className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
        <span>Click a role button for one-click demo login, or switch back to password login.</span>
      </div>

      <p className="mt-3 text-center text-sm text-gray-500">
        <button
          type="button"
          onClick={() => toggleLoginMode("traditional")}
          className="text-[#3d1209] font-semibold hover:text-amber-700 transition-colors"
        >
          Back to username &amp; password login
        </button>
      </p>
    </>
  );
};

export default LoginPage;