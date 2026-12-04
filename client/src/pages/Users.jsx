import { useCallback, useEffect, useMemo, useState } from "react";
import {
  HiUsers, HiUserPlus, HiMagnifyingGlass, HiShieldCheck,
  HiCheckCircle, HiNoSymbol, HiIdentification,
} from "react-icons/hi2";
import api from "../api/axios";
import {
  Badge, PageHeader, StatCard, RefreshButton, Spinner,
  ErrorBanner, SuccessBanner, EmptyState, Field, inputClass, Modal,
} from "../components/AdminBits";

const ROLE_OPTIONS = ["SUPER_ADMIN", "BRANCH_MANAGER", "OFFICER", "TELLER", "COMPLIANCE", "IT_ADMIN"];

const ROLE_LABELS = {
  SUPER_ADMIN: "Super Administrator",
  BRANCH_MANAGER: "Branch Manager",
  OFFICER: "Customer Service Officer",
  TELLER: "Teller",
  COMPLIANCE: "Compliance & Audit",
  IT_ADMIN: "IT Administrator",
};

const ROLE_TONE = {
  SUPER_ADMIN: "amber",
  BRANCH_MANAGER: "violet",
  OFFICER: "green",
  TELLER: "sky",
  COMPLIANCE: "red",
  IT_ADMIN: "slate",
};

function readUser() {
  try {
    return JSON.parse(localStorage.getItem("user") || "null");
  } catch {
    return null;
  }
}

function can(user, permission) {
  const perms = Array.isArray(user?.permissions) ? user.permissions : null;
  return perms ? perms.includes(permission) : true;
}

export default function Users() {
  const currentUser = readUser();
  const canAssign = can(currentUser, "role:assign");
  const isBranchScoped = Boolean(currentUser?.branchCode)
    && !["SUPER_ADMIN", "COMPLIANCE", "IT_ADMIN"].includes(currentUser?.role);

  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [query, setQuery] = useState("");
  const [showCreate, setShowCreate] = useState(false);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const { data } = await api.get("/users");
      setUsers(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load users.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return users;
    return users.filter((u) =>
      [u.fullName, u.username, u.role, u.roleLabel, u.branchCode, u.district, u.email, u.phone]
        .filter(Boolean)
        .some((v) => String(v).toLowerCase().includes(q))
    );
  }, [users, query]);

  const stats = useMemo(() => ({
    total: users.length,
    active: users.filter((u) => u.isActive).length,
    disabled: users.filter((u) => !u.isActive).length,
    privileged: users.filter((u) => ["SUPER_ADMIN", "BRANCH_MANAGER", "COMPLIANCE", "IT_ADMIN"].includes(u.role)).length,
  }), [users]);

  const changeRole = async (u, role) => {
    if (role === u.role) return;
    setBusyId(u.id);
    setError("");
    try {
      const { data } = await api.put(`/users/${u.id}/role`, { role });
      setUsers((prev) => prev.map((x) => (x.id === u.id ? data : x)));
      setNotice(`${u.fullName} is now ${ROLE_LABELS[data.role] || data.role}.`);
    } catch (err) {
      setError(err.response?.data?.message || "Could not change the role.");
    } finally {
      setBusyId(null);
    }
  };

  const toggleStatus = async (u) => {
    setBusyId(u.id);
    setError("");
    try {
      const { data } = await api.put(`/users/${u.id}/status`, { active: !u.isActive });
      setUsers((prev) => prev.map((x) => (x.id === u.id ? data : x)));
      setNotice(`${u.fullName} ${data.isActive ? "enabled" : "disabled"}.`);
    } catch (err) {
      setError(err.response?.data?.message || "Could not update the account status.");
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <PageHeader
        icon={HiUsers}
        title="Users & Roles"
        subtitle={
          isBranchScoped
            ? `Manage staff accounts for branch ${currentUser.branchCode} only.`
            : "Create staff accounts, assign roles, and enable or disable access."
        }
      >
        <RefreshButton onClick={load} loading={loading} />
        <button
          onClick={() => setShowCreate(true)}
          className="flex items-center gap-2 bg-[#3d1209] hover:bg-[#5a1b0e] text-white text-sm font-semibold px-4 py-2 rounded-xl transition-colors"
        >
          <HiUserPlus className="w-4 h-4" /> New user
        </button>
      </PageHeader>

      <ErrorBanner message={error} onClose={() => setError("")} />
      <SuccessBanner message={notice} />

      {isBranchScoped && (
        <div className="mb-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-2.5 text-xs text-amber-800">
          Branch scope is active. You only see and manage users attached to branch <span className="font-mono font-semibold">{currentUser.branchCode}</span>.
        </div>
      )}

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 mb-6">
        <StatCard icon={HiUsers} label="Total users" value={stats.total} tone="blue" />
        <StatCard icon={HiCheckCircle} label="Active" value={stats.active} tone="green" />
        <StatCard icon={HiNoSymbol} label="Disabled" value={stats.disabled} tone="red" />
        <StatCard icon={HiShieldCheck} label="Privileged" value={stats.privileged} tone="amber" />
      </div>

      <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 px-5 py-4 border-b border-gray-100">
          <h3 className="font-semibold text-gray-800">Staff directory</h3>
          <div className="flex items-center gap-2 border border-gray-200 rounded-xl px-3 py-1.5">
            <HiMagnifyingGlass className="w-4 h-4 text-gray-400" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search name, username, role..."
              className="text-sm outline-none bg-transparent w-56"
            />
          </div>
        </div>

        {loading ? (
          <div className="flex items-center justify-center gap-3 py-16 text-gray-400 text-sm">
            <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
            Loading users...
          </div>
        ) : filtered.length === 0 ? (
          <EmptyState icon={HiUsers} title="No users found" subtitle="Try a different search." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
                <tr>
                  <th className="px-5 py-3 font-semibold">Staff member</th>
                  <th className="px-5 py-3 font-semibold">Role</th>
                  <th className="px-5 py-3 font-semibold">Branch</th>
                  <th className="px-5 py-3 font-semibold">Status</th>
                  <th className="px-5 py-3 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {filtered.map((u) => {
                  const isSelf = currentUser?.id === u.id;
                  return (
                    <tr key={u.id} className="hover:bg-gray-50/60">
                      <td className="px-5 py-3">
                        <div className="flex items-center gap-3">
                          <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-[#3d1209] to-amber-600 flex items-center justify-center text-white text-xs font-bold flex-shrink-0">
                            {(u.fullName || u.username || "?").slice(0, 1).toUpperCase()}
                          </div>
                          <div className="min-w-0">
                            <p className="font-medium text-gray-800 truncate">{u.fullName}{isSelf && <span className="ml-1 text-[10px] text-amber-600">(you)</span>}</p>
                            <p className="text-[11px] text-gray-400 font-mono">@{u.username} · {u.email || "no email"}</p>
                          </div>
                        </div>
                      </td>
                      <td className="px-5 py-3">
                        {canAssign ? (
                          <select
                            value={u.role}
                            disabled={busyId === u.id}
                            onChange={(e) => changeRole(u, e.target.value)}
                            className="text-xs border border-gray-200 rounded-lg px-2 py-1.5 bg-white text-gray-700 focus:outline-none focus:border-[#3d1209] disabled:opacity-60"
                          >
                            {ROLE_OPTIONS.map((r) => <option key={r} value={r}>{ROLE_LABELS[r]}</option>)}
                          </select>
                        ) : (
                          <Badge tone={ROLE_TONE[u.role] || "gray"}>{u.roleLabel || ROLE_LABELS[u.role] || u.role}</Badge>
                        )}
                      </td>
                      <td className="px-5 py-3 text-xs text-gray-500">
                        {u.branchCode ? <span className="font-mono">{u.branchCode}</span> : <span className="text-gray-400">Bank-wide</span>}
                        <div className="text-[11px] text-gray-400">{u.district || "—"}</div>
                      </td>
                      <td className="px-5 py-3">
                        <Badge tone={u.isActive ? "green" : "gray"}>{u.isActive ? "Active" : "Disabled"}</Badge>
                      </td>
                      <td className="px-5 py-3 text-right">
                        <button
                          onClick={() => toggleStatus(u)}
                          disabled={busyId === u.id || isSelf}
                          title={isSelf ? "You cannot disable your own account" : undefined}
                          className={`text-xs font-semibold px-3 py-1.5 rounded-lg border transition-colors disabled:opacity-40 ${
                            u.isActive
                              ? "border-red-200 text-red-600 hover:bg-red-50"
                              : "border-green-200 text-green-700 hover:bg-green-50"
                          }`}
                        >
                          {u.isActive ? "Disable" : "Enable"}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {showCreate && (
        <CreateUserModal
          canAssign={canAssign}
          isBranchScoped={isBranchScoped}
          branchCode={currentUser?.branchCode || ""}
          onClose={() => setShowCreate(false)}
          onCreated={(created) => {
            setShowCreate(false);
            setNotice(`Account @${created.username} created.`);
            load();
          }}
        />
      )}
    </div>
  );
}

function CreateUserModal({ canAssign, isBranchScoped, branchCode, onClose, onCreated }) {
  const [form, setForm] = useState({
    fullName: "",
    username: "",
    password: "",
    role: "OFFICER",
    branchCode: isBranchScoped ? branchCode : "",
    district: isBranchScoped ? "Main" : "Head Office",
    email: "",
    phone: "",
  });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));
  const roles = canAssign ? ROLE_OPTIONS : ["OFFICER", "TELLER"];

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    if (!form.fullName.trim() || !form.username.trim() || !form.password) {
      setError("Full name, username and password are required.");
      return;
    }
    if (form.password.length < 8 || !/[A-Z]/.test(form.password) || !/[a-z]/.test(form.password) || !/[0-9]/.test(form.password)) {
      setError("Password must be 8+ characters with upper case, lower case and a number.");
      return;
    }
    setBusy(true);
    try {
      const { data } = await api.post("/users", {
        fullName: form.fullName.trim(),
        username: form.username.trim(),
        password: form.password,
        role: form.role,
        branchCode: form.branchCode.trim() || null,
        district: form.district.trim() || null,
        email: form.email.trim() || null,
        phone: form.phone.trim() || null,
      });
      onCreated(data);
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data?.errors?.[0] || "Could not create the user.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal icon={HiUserPlus} title="Create staff account" subtitle="The new user can sign in immediately" onClose={onClose} wide>
      <form onSubmit={submit} className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Field label="Full name">
            <input className={inputClass} value={form.fullName} onChange={set("fullName")} placeholder="e.g. Hanna Girma" />
          </Field>
          <Field label="Username">
            <input className={inputClass} value={form.username} onChange={set("username")} placeholder="e.g. hanna.girma" />
          </Field>
          <Field label="Password" hint="8+ chars, upper & lower case, one number.">
            <input type="password" className={inputClass} value={form.password} onChange={set("password")} placeholder="Set a strong password" />
          </Field>
          <Field label="Role">
            <select className={inputClass} value={form.role} onChange={set("role")}>
              {roles.map((r) => <option key={r} value={r}>{ROLE_LABELS[r]}</option>)}
            </select>
          </Field>
          <Field
            label="Branch code (optional)"
            hint={isBranchScoped ? "Branch managers can only create users in their own branch." : undefined}
          >
            <input
              className={`${inputClass} ${isBranchScoped ? "bg-gray-50 text-gray-500" : ""}`}
              value={form.branchCode}
              onChange={set("branchCode")}
              readOnly={isBranchScoped}
              placeholder="e.g. 101 (blank = bank-wide)"
            />
          </Field>
          <Field label="District">
            <input className={inputClass} value={form.district} onChange={set("district")} placeholder="e.g. Head Office" />
          </Field>
          <Field label="Email (optional)">
            <input type="email" className={inputClass} value={form.email} onChange={set("email")} placeholder="name@bunnabank.et" />
          </Field>
          <Field label="Phone (optional)">
            <input className={inputClass} value={form.phone} onChange={set("phone")} placeholder="0911000000" />
          </Field>
        </div>
        {!canAssign && (
          <p className="text-[11px] text-amber-700 bg-amber-50 border border-amber-200 rounded-lg px-3 py-2">
            Your role can create Officer and Teller accounts only. A Super Administrator can assign privileged roles.
          </p>
        )}
        {error && <p className="text-xs text-red-600 bg-red-50 rounded-lg px-3 py-2">{error}</p>}
        <div className="flex gap-3 pt-1">
          <button type="button" onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">
            Cancel
          </button>
          <button type="submit" disabled={busy} className="flex-1 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-2.5 rounded-xl text-sm flex items-center justify-center gap-2 disabled:opacity-60">
            {busy ? <><Spinner /> Creating...</> : <><HiIdentification className="w-4 h-4" /> Create user</>}
          </button>
        </div>
      </form>
    </Modal>
  );
}
