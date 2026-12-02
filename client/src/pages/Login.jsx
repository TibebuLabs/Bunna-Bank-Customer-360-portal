import React, { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  HiEnvelope, HiLockClosed, HiEye, HiEyeSlash, HiArrowRight, HiBuildingLibrary,
  HiShieldCheck, HiBuildingOffice2, HiUserGroup, HiBanknotes,
  HiClipboardDocumentCheck, HiCpuChip, HiSparkles,
} from "react-icons/hi2";

const DEMO_ROLES = [
  { role: "SUPER_ADMIN",    label: "Super Admin",      desc: "Everything",        icon: HiShieldCheck,           color: "from-amber-500 to-amber-700" },
  { role: "BRANCH_MANAGER", label: "Branch Manager",   desc: "Approvals",        icon: HiBuildingOffice2,        color: "from-orange-500 to-amber-700" },
  { role: "OFFICER",        label: "Officer",          desc: "Customer service", icon: HiUserGroup,              color: "from-emerald-500 to-teal-700" },
  { role: "TELLER",         label: "Teller",           desc: "Branch counter",   icon: HiBanknotes,              color: "from-sky-500 to-blue-700" },
  { role: "COMPLIANCE",     label: "Compliance",       desc: "Audit & reports",  icon: HiClipboardDocumentCheck, color: "from-violet-500 to-purple-700" },
  { role: "IT_ADMIN",       label: "IT Admin",         desc: "Users & systems",  icon: HiCpuChip,                color: "from-slate-500 to-slate-700" },
];

const LoginPage = () => {
  const navigate = useNavigate();
  const [showPassword, setShowPassword] = useState(false);
  const [formData, setFormData] = useState({ username: "", password: "" });
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [demoLoading, setDemoLoading] = useState("");

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    if (errors[name]) setErrors((prev) => ({ ...prev, [name]: "" }));
  };

  const validate = () => {
    const errs = {};
    if (!formData.username.trim()) errs.username = "Username is required";
    if (!formData.password) errs.password = "Password is required";
    return errs;
  };

  const persistSession = (data) => {
    if (!data?.token || !data?.user) throw new Error("Unexpected response from the server");
    localStorage.setItem("token", data.token);
    localStorage.setItem("user", JSON.stringify(data.user));
    navigate("/dashboard");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const errs = validate();
    if (Object.keys(errs).length > 0) return setErrors(errs);

    setLoading(true);
    setErrors({});
    try {
      const res = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username: formData.username.trim(), password: formData.password }),
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        setErrors({ general: data.message || "Invalid username or password" });
        return;
      }
      persistSession(data);
    } catch {
      setErrors({ general: "Cannot reach the API. Start the Spring Boot backend on port 8080." });
    } finally {
      setLoading(false);
    }
  };

  const demoLogin = async (role) => {
    setDemoLoading(role);
    setErrors({});
    try {
      const res = await fetch("/api/auth/demo-login", {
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
    } catch {
      setErrors({ general: "Cannot reach the API. Start the Spring Boot backend on port 8080." });
    } finally {
      setDemoLoading("");
    }
  };

  return (
    <div className="min-h-screen flex bg-[#fdf8f5]">
      {/* Left Panel */}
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
            <p className="text-amber-300 text-xs font-semibold mb-1">Demo credentials</p>
            <p className="text-amber-100/80 text-xs">Username: <span className="font-mono text-white">admin</span></p>
            <p className="text-amber-100/80 text-xs">Password: <span className="font-mono text-white">Admin@123</span></p>
            <p className="text-amber-100/70 text-[11px] mt-2">Or use one-click demo access on the right — no password needed.</p>
          </div>
        </div>
      </div>

      {/* Right Panel */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-8">
        <div className="w-full max-w-md">
          <div className="flex lg:hidden items-center gap-3 mb-8 justify-center">
            <div className="w-12 h-12 bg-gradient-to-br from-amber-400 to-amber-600 rounded-xl flex items-center justify-center">
              <HiBuildingLibrary className="text-white w-6 h-6" />
            </div>
            <h1 className="text-2xl font-bold text-[#3d1209]">Bunna Bank</h1>
          </div>

          <h2 className="text-2xl font-bold text-gray-800 mb-1">Sign In</h2>
          <p className="text-gray-500 text-sm mb-6">Enter your credentials, or pick a role to explore the demo.</p>

          {errors.general && (
            <div className="mb-5 p-3 bg-red-50 border-l-4 border-[#3d1209] rounded-r-lg text-sm text-[#3d1209]">
              {errors.general}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1.5">Username</label>
              <div className="relative">
                <HiEnvelope className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
                <input type="text" name="username" value={formData.username} onChange={handleChange}
                  placeholder="e.g. admin"
                  className={`w-full pl-9 pr-4 py-3 rounded-xl border-2 text-sm transition-colors focus:outline-none focus:ring-2 focus:ring-[#3d1209]/20 ${errors.username ? "border-red-400 bg-red-50" : "border-gray-200 focus:border-[#3d1209]"}`} />
              </div>
              {errors.username && <p className="mt-1 text-xs text-red-600">{errors.username}</p>}
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1.5">Password</label>
              <div className="relative">
                <HiLockClosed className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
                <input type={showPassword ? "text" : "password"} name="password" value={formData.password} onChange={handleChange}
                  placeholder="Enter your password"
                  className={`w-full pl-9 pr-10 py-3 rounded-xl border-2 text-sm transition-colors focus:outline-none focus:ring-2 focus:ring-[#3d1209]/20 ${errors.password ? "border-red-400 bg-red-50" : "border-gray-200 focus:border-[#3d1209]"}`} />
                <button type="button" onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-[#3d1209] transition-colors">
                  {showPassword ? <HiEyeSlash className="w-4 h-4" /> : <HiEye className="w-4 h-4" />}
                </button>
              </div>
              {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password}</p>}
            </div>

            <button type="submit" disabled={loading}
              className="w-full bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-3 rounded-xl transition-colors flex items-center justify-center gap-2 disabled:opacity-60 disabled:cursor-not-allowed">
              {loading
                ? <><div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />Signing in...</>
                : <>Sign In <HiArrowRight className="w-4 h-4" /></>}
            </button>
          </form>

          <div className="flex items-center gap-3 my-6">
            <div className="h-px flex-1 bg-gray-200" />
            <span className="text-[11px] font-semibold uppercase tracking-wide text-gray-400">or explore the demo</span>
            <div className="h-px flex-1 bg-gray-200" />
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            {DEMO_ROLES.map(({ role, label, desc, icon: Icon, color }) => (
              <button key={role} type="button" onClick={() => demoLogin(role)} disabled={!!demoLoading}
                className="group flex items-center gap-2.5 rounded-xl border border-gray-200 bg-white px-3 py-2.5 text-left transition-all hover:border-amber-300 hover:shadow-md disabled:opacity-60">
                <span className={`w-8 h-8 rounded-lg bg-gradient-to-br ${color} flex items-center justify-center flex-shrink-0`}>
                  {demoLoading === role
                    ? <div className="w-3.5 h-3.5 border-2 border-white/40 border-t-white rounded-full animate-spin" />
                    : <Icon className="w-4 h-4 text-white" />}
                </span>
                <span className="min-w-0">
                  <span className="block text-xs font-semibold text-gray-800 truncate">{label}</span>
                  <span className="block text-[10px] text-gray-400 truncate">{desc}</span>
                </span>
              </button>
            ))}
          </div>

          <div className="mt-4 flex items-start gap-2 rounded-xl bg-amber-50 border border-amber-200 px-3 py-2.5 text-[11px] text-amber-800">
            <HiSparkles className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
            <span>Demo data is seeded automatically. Every seeded customer, transaction, unlock request and SMS is safe to explore.</span>
          </div>

          <p className="text-center text-sm text-gray-500 mt-6">
            Don&apos;t have an account?{" "}
            <Link to="/register" className="text-[#3d1209] font-semibold hover:text-amber-700 transition-colors">Register</Link>
          </p>
        </div>
      </div>
    </div>
  );
};

export default LoginPage;
