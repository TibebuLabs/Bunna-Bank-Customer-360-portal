import { useCallback, useEffect, useMemo, useState } from "react";
import {
  HiLockOpen, HiLockClosed, HiShieldCheck, HiClock, HiCheckCircle, HiXCircle,
  HiPlus, HiKey, HiInboxStack, HiExclamationCircle, HiUsers, HiMagnifyingGlass,
  HiArrowPath, HiXMark, HiUserCircle,
} from "react-icons/hi2";
import api from "../api/axios";
import {
  Badge, PageHeader, StatCard, RefreshButton, Spinner,
  ErrorBanner, SuccessBanner, EmptyState, Field, inputClass, Modal,
} from "../components/AdminBits";

const STATUS_TONE = {
  PENDING_VERIFICATION: "amber",
  PENDING_APPROVAL: "blue",
  COMPLETED: "green",
  REJECTED: "red",
  EXPIRED: "gray",
};

const STATUS_LABEL = {
  PENDING_VERIFICATION: "Awaiting code",
  PENDING_APPROVAL: "Awaiting approval",
  COMPLETED: "Completed",
  REJECTED: "Rejected",
  EXPIRED: "Expired",
};

const FILTERS = ["ALL", "PENDING_VERIFICATION", "PENDING_APPROVAL", "COMPLETED", "REJECTED"];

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

function fmt(value) {
  if (!value) return "—";
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? value : d.toLocaleString();
}

export default function Unlock() {
  const user = readUser();
  const canCbs = can(user, "cbs:user:view");
  const canCustomer = can(user, "account:unlock:view");
  const [tab, setTab] = useState(canCbs ? "cbs" : "customer");

  return (
    <div>
      <PageHeader
        icon={HiLockOpen}
        title="Unlock CBS Users"
        subtitle={
          canCbs
            ? "View and unlock CBS staff logins within your branch. Password resets are restricted to authorized roles."
            : "Verify a customer and raise an account unlock request for supervisor approval."
        }
      />

      {canCbs && canCustomer && (
        <div className="flex gap-1.5 mb-5">
          <TabButton active={tab === "cbs"} onClick={() => setTab("cbs")} icon={HiUsers}>
            CBS Users
          </TabButton>
          <TabButton active={tab === "customer"} onClick={() => setTab("customer")} icon={HiUserCircle}>
            Customer Accounts
          </TabButton>
        </div>
      )}

      {tab === "cbs" && canCbs ? (
        <CbsUsersPanel currentUser={user} />
      ) : canCustomer ? (
        <CustomerUnlockPanel />
      ) : (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm">
          <EmptyState
            icon={HiLockOpen}
            title="Unlock access is not available for your role"
            subtitle="Contact a branch manager or administrator if you need access."
          />
        </div>
      )}
    </div>
  );
}

function TabButton({ active, onClick, icon: Icon, children }) {
  return (
    <button
      onClick={onClick}
      className={`flex items-center gap-2 text-sm font-semibold px-4 py-2 rounded-xl border transition-colors ${
        active
          ? "bg-[#3d1209] text-white border-[#3d1209]"
          : "bg-white text-gray-500 border-gray-200 hover:border-amber-300 hover:text-[#3d1209]"
      }`}
    >
      <Icon className="w-4 h-4" /> {children}
    </button>
  );
}

function CbsUsersPanel({ currentUser }) {
  const canUnlock = can(currentUser, "cbs:user:unlock");
  const canReset = can(currentUser, "erp:password:reset");

  const [users, setUsers] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [query, setQuery] = useState("");
  const [busyId, setBusyId] = useState(null);
  const [resetResult, setResetResult] = useState(null);

  const [form, setForm] = useState({ userId: "", remarks: "" });
  const [formBusy, setFormBusy] = useState(false);
  const [formError, setFormError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [listRes, statsRes] = await Promise.all([
        api.get("/cbs-users"),
        api.get("/cbs-users/stats"),
      ]);
      setUsers(listRes.data.users || []);
      setStats(statsRes.data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load CBS users.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return users.filter((u) => {
      if (statusFilter === "LOCKED" && u.isActive) return false;
      if (statusFilter === "ACTIVE" && !u.isActive) return false;
      if (!q) return true;
      return [u.userId, u.fullName, u.role, u.roleLabel, u.branchCode, u.email, u.phone]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(q));
    });
  }, [users, statusFilter, query]);

  const unlockFromForm = async (e) => {
    e.preventDefault();
    setFormError("");
    setNotice("");
    if (!form.userId.trim()) {
      setFormError("Enter the CBS User ID to unlock.");
      return;
    }
    setFormBusy(true);
    try {
      const { data } = await api.post("/cbs-users/unlock", {
        userId: form.userId.trim(),
        remarks: form.remarks.trim() || null,
      });
      setNotice(`CBS user ${data.userId} (${data.fullName}) is now unlocked.`);
      setForm({ userId: "", remarks: "" });
      load();
    } catch (err) {
      setFormError(err.response?.data?.message || "Could not unlock that CBS user.");
    } finally {
      setFormBusy(false);
    }
  };

  const clearForm = () => {
    setForm({ userId: "", remarks: "" });
    setFormError("");
    setNotice("");
  };

  const rowAction = async (user, action) => {
    setBusyId(user.id);
    setError("");
    setNotice("");
    try {
      if (action === "unlock") {
        const { data } = await api.post(`/cbs-users/${user.id}/unlock`, {
          remarks: "Unlocked from branch CBS directory.",
        });
        setNotice(`CBS user ${data.userId} unlocked.`);
      } else {
        const { data } = await api.post(`/cbs-users/${user.id}/lock`, {
          remarks: "Locked from branch CBS directory.",
        });
        setNotice(`CBS user ${data.userId} locked.`);
      }
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Could not update that CBS user.");
    } finally {
      setBusyId(null);
    }
  };

  const resetPassword = async (user) => {
    setBusyId(user.id);
    setError("");
    setNotice("");
    try {
      const { data } = await api.post(`/cbs-users/${user.id}/reset-password`);
      setResetResult(data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not reset the ERP password.");
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <ErrorBanner message={error} onClose={() => setError("")} />
      <SuccessBanner message={notice} />

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 mb-6">
        <StatCard icon={HiUsers} label="CBS users" value={stats?.total ?? "—"} tone="blue" />
        <StatCard icon={HiCheckCircle} label="Active" value={stats?.active ?? "—"} tone="green" />
        <StatCard icon={HiLockClosed} label="Locked" value={stats?.locked ?? "—"} tone="red" />
        <StatCard icon={HiShieldCheck} label="Branch scope" value={currentUser?.branchCode || "Bank-wide"} tone="amber" />
      </div>

      <div className="bg-white rounded-3xl border border-gray-100 shadow-sm p-6 sm:p-8 mb-6">
        <div className="flex items-start gap-4">
          <div className="w-12 h-12 rounded-2xl bg-emerald-50 border border-emerald-100 flex items-center justify-center flex-shrink-0">
            <HiLockOpen className="w-6 h-6 text-emerald-600" />
          </div>
          <div>
            <h2 className="text-xl font-bold text-gray-800">Unlock CBS Users</h2>
            <p className="text-sm text-gray-500 mt-1">
              Enter the staff User ID and a remark. Locked CBS logins in your branch are enabled immediately.
            </p>
          </div>
        </div>

        <form onSubmit={unlockFromForm} className="mt-6 space-y-5 max-w-xl">
          <Field label="User ID" hint="The CBS / ERP login ID, for example cbs101.teller.">
            <input
              className={inputClass}
              value={form.userId}
              onChange={(e) => setForm((f) => ({ ...f, userId: e.target.value }))}
              placeholder="Enter CBS User ID"
              autoComplete="off"
            />
          </Field>
          <Field label="Remarks">
            <textarea
              className={inputClass}
              rows={4}
              value={form.remarks}
              onChange={(e) => setForm((f) => ({ ...f, remarks: e.target.value }))}
              placeholder="Reason for unlocking this CBS user..."
            />
          </Field>
          {formError && <p className="text-xs text-red-600 bg-red-50 rounded-lg px-3 py-2">{formError}</p>}
          <div className="flex gap-3">
            <button
              type="submit"
              disabled={formBusy || !canUnlock}
              className="flex items-center justify-center gap-2 bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-bold px-8 py-2.5 rounded-xl transition-colors disabled:opacity-50"
            >
              {formBusy ? <><Spinner /> Unlocking...</> : <><HiLockOpen className="w-4 h-4" /> UnLock</>}
            </button>
            <button
              type="button"
              onClick={clearForm}
              className="flex items-center justify-center gap-2 bg-red-600 hover:bg-red-700 text-white text-sm font-bold px-8 py-2.5 rounded-xl transition-colors"
            >
              <HiXMark className="w-4 h-4" /> Clear
            </button>
          </div>
          {!canUnlock && (
            <p className="text-[11px] text-amber-700 bg-amber-50 border border-amber-200 rounded-lg px-3 py-2">
              Your role can view CBS users but cannot unlock them.
            </p>
          )}
        </form>
      </div>

      <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 px-5 py-4 border-b border-gray-100">
          <div>
            <h3 className="font-semibold text-gray-800">Branch CBS directory</h3>
            <p className="text-[11px] text-gray-400 mt-0.5">
              {currentUser?.branchCode ? `Showing branch ${currentUser.branchCode}` : "Showing all branches"}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <div className="flex gap-1">
              {["ALL", "ACTIVE", "LOCKED"].map((value) => (
                <button
                  key={value}
                  onClick={() => setStatusFilter(value)}
                  className={`text-[11px] font-semibold px-2.5 py-1 rounded-full border transition-colors ${
                    statusFilter === value
                      ? "bg-[#3d1209] text-white border-[#3d1209]"
                      : "bg-white text-gray-500 border-gray-200 hover:border-amber-300"
                  }`}
                >
                  {value === "ALL" ? "All" : value === "ACTIVE" ? "Active" : "Locked"}
                </button>
              ))}
            </div>
            <div className="flex items-center gap-2 border border-gray-200 rounded-xl px-3 py-1.5">
              <HiMagnifyingGlass className="w-4 h-4 text-gray-400" />
              <input
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Search user ID, name..."
                className="text-sm outline-none bg-transparent w-48"
              />
            </div>
            <button
              onClick={load}
              disabled={loading}
              className="flex items-center gap-1.5 text-xs font-semibold text-gray-500 hover:text-[#3d1209] px-2 py-1.5"
            >
              <HiArrowPath className={`w-4 h-4 ${loading ? "animate-spin" : ""}`} /> Refresh
            </button>
          </div>
        </div>

        {loading ? (
          <div className="flex items-center justify-center gap-3 py-16 text-gray-400 text-sm">
            <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
            Loading CBS users...
          </div>
        ) : filtered.length === 0 ? (
          <EmptyState icon={HiUsers} title="No CBS users found" subtitle="Try a different filter or search." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
                <tr>
                  <th className="px-5 py-3 font-semibold">User ID</th>
                  <th className="px-5 py-3 font-semibold">Staff member</th>
                  <th className="px-5 py-3 font-semibold">Role</th>
                  <th className="px-5 py-3 font-semibold">Branch</th>
                  <th className="px-5 py-3 font-semibold">Status</th>
                  <th className="px-5 py-3 font-semibold">Last login</th>
                  <th className="px-5 py-3 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {filtered.map((u) => {
                  const busy = busyId === u.id;
                  return (
                    <tr key={u.id} className="hover:bg-gray-50/60">
                      <td className="px-5 py-3 font-mono text-xs text-gray-700">{u.userId}</td>
                      <td className="px-5 py-3">
                        <div className="flex items-center gap-3">
                          <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-[#3d1209] to-amber-600 flex items-center justify-center text-white text-xs font-bold flex-shrink-0">
                            {(u.fullName || u.userId || "?").slice(0, 1).toUpperCase()}
                          </div>
                          <div className="min-w-0">
                            <p className="font-medium text-gray-800 truncate">{u.fullName}</p>
                            <p className="text-[11px] text-gray-400 truncate">{u.email || u.phone || "—"}</p>
                          </div>
                        </div>
                      </td>
                      <td className="px-5 py-3">
                        <Badge tone={ROLE_TONE[u.role] || "gray"}>{u.roleLabel || u.role}</Badge>
                      </td>
                      <td className="px-5 py-3 text-xs text-gray-500">
                        {u.branchCode ? <span className="font-mono">{u.branchCode}</span> : "Bank-wide"}
                      </td>
                      <td className="px-5 py-3">
                        <Badge tone={u.isActive ? "green" : "red"}>{u.isActive ? "Active" : "Locked"}</Badge>
                      </td>
                      <td className="px-5 py-3 text-xs text-gray-400">{fmt(u.lastLoginAt)}</td>
                      <td className="px-5 py-3">
                        <div className="flex items-center justify-end gap-2">
                          {canUnlock && (
                            u.isActive ? (
                              <button
                                onClick={() => rowAction(u, "lock")}
                                disabled={busy}
                                className="text-xs font-semibold px-2.5 py-1.5 rounded-lg border border-red-200 text-red-600 hover:bg-red-50 disabled:opacity-50"
                              >
                                Lock
                              </button>
                            ) : (
                              <button
                                onClick={() => rowAction(u, "unlock")}
                                disabled={busy}
                                className="text-xs font-semibold px-2.5 py-1.5 rounded-lg border border-emerald-200 text-emerald-700 hover:bg-emerald-50 disabled:opacity-50"
                              >
                                Unlock
                              </button>
                            )
                          )}
                          {canReset && (
                            <button
                              onClick={() => resetPassword(u)}
                              disabled={busy}
                              className="text-xs font-semibold px-2.5 py-1.5 rounded-lg border border-amber-200 text-amber-700 hover:bg-amber-50 disabled:opacity-50"
                            >
                              Reset ERP
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {resetResult && (
        <ResetPasswordModal result={resetResult} onClose={() => setResetResult(null)} />
      )}
    </div>
  );
}

function ResetPasswordModal({ result, onClose }) {
  const [copied, setCopied] = useState(false);

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(result.temporaryPassword);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  };

  return (
    <Modal icon={HiKey} title="ERP password reset" subtitle={`${result.fullName} · ${result.userId}`} onClose={onClose}>
      <div className="space-y-4">
        <div className="rounded-xl bg-amber-50 border border-amber-200 px-4 py-3 text-xs text-amber-800">
          {result.message}
        </div>
        <div className="rounded-xl bg-[#3d1209] text-white px-5 py-4">
          <p className="text-[10px] uppercase tracking-wide text-amber-300/70">Temporary password</p>
          <p className="font-mono text-2xl font-bold tracking-[0.2em] mt-1">{result.temporaryPassword}</p>
        </div>
        <p className="text-[11px] text-gray-400">
          This password is shown once and is not stored in readable form. The user should change it after signing in.
        </p>
        <div className="flex gap-3 pt-1">
          <button onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">
            Close
          </button>
          <button onClick={copy} className="flex-1 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-2.5 rounded-xl text-sm">
            {copied ? "Copied" : "Copy password"}
          </button>
        </div>
      </div>
    </Modal>
  );
}

function CustomerUnlockPanel() {
  const user = readUser();
  const canRequest = can(user, "account:unlock:request");
  const canApprove = can(user, "account:unlock:approve");

  const [requests, setRequests] = useState([]);
  const [stats, setStats] = useState(null);
  const [filter, setFilter] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const [showCreate, setShowCreate] = useState(false);
  const [decision, setDecision] = useState(null); // { request, action }

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = filter === "ALL" ? "" : `?status=${filter}`;
      const [listRes, statsRes] = await Promise.all([
        api.get(`/unlock/requests${params}`),
        api.get("/unlock/stats"),
      ]);
      setRequests(listRes.data.requests || []);
      setStats(statsRes.data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load unlock requests.");
    } finally {
      setLoading(false);
    }
  }, [filter]);

  useEffect(() => {
    load();
  }, [load]);

  const onCreated = (message) => {
    setShowCreate(false);
    setNotice(message);
    load();
  };

  const onDecision = (message) => {
    setDecision(null);
    setNotice(message);
    load();
  };

  return (
    <div>
      <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
        <div>
          <h2 className="text-lg font-bold text-gray-800">Customer account unlock</h2>
          <p className="text-sm text-gray-500">Verify a customer, raise an unlock or reset request, then have a supervisor approve it.</p>
        </div>
        <div className="flex items-center gap-2">
          <RefreshButton onClick={load} loading={loading} />
          {canRequest && (
            <button
              onClick={() => setShowCreate(true)}
              className="flex items-center gap-2 bg-[#3d1209] hover:bg-[#5a1b0e] text-white text-sm font-semibold px-4 py-2 rounded-xl transition-colors"
            >
              <HiPlus className="w-4 h-4" /> New request
            </button>
          )}
        </div>
      </div>

      <ErrorBanner message={error} onClose={() => setError("")} />
      <SuccessBanner message={notice} />

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 mb-6">
        <StatCard icon={HiClock} label="Pending" value={stats?.pending ?? "—"} tone="amber" />
        <StatCard icon={HiCheckCircle} label="Completed" value={stats?.completed ?? "—"} tone="green" />
        <StatCard icon={HiXCircle} label="Rejected" value={stats?.rejected ?? "—"} tone="red" />
        <StatCard icon={HiInboxStack} label="All requests" value={stats?.total ?? "—"} tone="blue" />
      </div>

      <div className="flex flex-wrap gap-1.5 mb-4">
        {FILTERS.map((f) => (
          <button
            key={f}
            onClick={() => setFilter(f)}
            className={`text-xs font-semibold px-3 py-1.5 rounded-full border transition-colors ${
              filter === f
                ? "bg-[#3d1209] text-white border-[#3d1209]"
                : "bg-white text-gray-500 border-gray-200 hover:border-amber-300 hover:text-[#3d1209]"
            }`}
          >
            {f === "ALL" ? "All" : STATUS_LABEL[f]}
          </button>
        ))}
      </div>

      <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
        {loading ? (
          <div className="flex items-center justify-center gap-3 py-16 text-gray-400 text-sm">
            <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
            Loading requests...
          </div>
        ) : requests.length === 0 ? (
          <EmptyState
            icon={HiInboxStack}
            title="No unlock requests here"
            subtitle={canRequest ? "Create one with the button above." : "Requests raised by officers will appear here."}
          />
        ) : (
          <div className="divide-y divide-gray-50">
            {requests.map((r) => (
              <div key={r.id} className="p-4 sm:p-5 flex flex-col lg:flex-row lg:items-center gap-4">
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <span className="font-semibold text-gray-800 text-sm">{r.customerName}</span>
                    <Badge tone={STATUS_TONE[r.status] || "gray"}>{STATUS_LABEL[r.status] || r.status}</Badge>
                    <Badge tone={r.requestType === "RESET" ? "violet" : "slate"}>{r.requestType}</Badge>
                    {r.branchCode && <span className="text-[11px] font-mono text-gray-400">Branch {r.branchCode}</span>}
                    <span className="text-[11px] font-mono text-gray-400">{r.referenceCode}</span>
                  </div>
                  <div className="text-xs text-gray-500 mt-1">
                    Account <span className="font-mono text-gray-700">{r.accountNo}</span>
                    <span className="mx-1.5 text-gray-300">·</span>
                    Requested by <span className="font-medium">{r.requestedBy}</span>
                    <span className="mx-1.5 text-gray-300">·</span>
                    {fmt(r.createdAt)}
                  </div>
                  <p className="text-xs text-gray-500 mt-1.5 line-clamp-2">{r.reason}</p>
                  {r.decisionNote && (
                    <p className="text-[11px] text-gray-400 mt-1">
                      <span className="font-semibold text-gray-500">Decision:</span> {r.decisionNote}
                    </p>
                  )}
                </div>

                <div className="flex items-center gap-2 flex-shrink-0">
                  {r.status === "PENDING_APPROVAL" && canApprove && (
                    <>
                      <button
                        onClick={() => setDecision({ request: r, action: "approve" })}
                        className="flex items-center gap-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold px-3 py-2 rounded-lg transition-colors"
                      >
                        <HiCheckCircle className="w-4 h-4" /> Approve
                      </button>
                      <button
                        onClick={() => setDecision({ request: r, action: "reject" })}
                        className="flex items-center gap-1.5 bg-white border border-red-200 text-red-600 hover:bg-red-50 text-xs font-semibold px-3 py-2 rounded-lg transition-colors"
                      >
                        <HiXCircle className="w-4 h-4" /> Reject
                      </button>
                    </>
                  )}
                  {r.status === "PENDING_VERIFICATION" && (
                    <span className="text-[11px] text-amber-600 bg-amber-50 border border-amber-200 px-2.5 py-1 rounded-full">
                      Code not confirmed yet
                    </span>
                  )}
                  {r.status === "COMPLETED" && (
                    <span className="text-[11px] text-gray-400">Approved by {r.approvedBy || "—"}</span>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {showCreate && <CreateRequestModal onClose={() => setShowCreate(false)} onCreated={onCreated} />}
      {decision && (
        <DecisionModal
          request={decision.request}
          action={decision.action}
          onClose={() => setDecision(null)}
          onDone={onDecision}
        />
      )}
    </div>
  );
}

function CreateRequestModal({ onClose, onCreated }) {
  const [step, setStep] = useState("form");
  const [form, setForm] = useState({
    accountNo: "1019501030289",
    requestType: "UNLOCK",
    reason: "Customer requested reactivation after identity verification at the branch.",
  });
  const [otp, setOtp] = useState("");
  const [otpData, setOtpData] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submitForm = async (e) => {
    e.preventDefault();
    setError("");
    if (!form.accountNo.trim() || !form.reason.trim()) {
      setError("Account number and reason are required.");
      return;
    }
    setBusy(true);
    try {
      const { data } = await api.post("/unlock/requests", {
        accountNo: form.accountNo.trim(),
        requestType: form.requestType,
        reason: form.reason.trim(),
      });
      setOtpData(data);
      setOtp(data.demoOtp || "");
      setStep("otp");
    } catch (err) {
      setError(err.response?.data?.message || "Could not create the request.");
    } finally {
      setBusy(false);
    }
  };

  const submitOtp = async (e) => {
    e.preventDefault();
    setError("");
    if (!otp.trim()) {
      setError("Enter the verification code.");
      return;
    }
    setBusy(true);
    try {
      await api.post(`/unlock/requests/${otpData.requestId}/verify`, { code: otp.trim() });
      onCreated(`Request ${otpData.referenceCode} verified and sent to a supervisor for approval.`);
    } catch (err) {
      setError(err.response?.data?.message || "Could not verify the code.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal
      icon={step === "form" ? HiLockOpen : HiKey}
      title={step === "form" ? "New unlock request" : "Confirm verification code"}
      subtitle={step === "form" ? "Step 1 of 2 · customer details" : "Step 2 of 2 · verify the customer"}
      onClose={onClose}
    >
      {step === "form" ? (
        <form onSubmit={submitForm} className="space-y-4">
          <Field label="Account number">
            <input className={inputClass} value={form.accountNo} onChange={set("accountNo")} placeholder="e.g. 1019501030289" />
          </Field>
          <Field label="Request type">
            <select className={inputClass} value={form.requestType} onChange={set("requestType")}>
              <option value="UNLOCK">Unlock / reactivate account</option>
              <option value="RESET">Reset customer access</option>
            </select>
          </Field>
          <Field label="Reason" hint="Record what the customer presented and what you verified.">
            <textarea className={inputClass} rows={3} value={form.reason} onChange={set("reason")} />
          </Field>
          {error && <p className="text-xs text-red-600 bg-red-50 rounded-lg px-3 py-2">{error}</p>}
          <div className="flex gap-3 pt-1">
            <button type="button" onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">
              Cancel
            </button>
            <button type="submit" disabled={busy} className="flex-1 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-2.5 rounded-xl text-sm flex items-center justify-center gap-2 disabled:opacity-60">
              {busy ? <><Spinner /> Generating code...</> : <><HiKey className="w-4 h-4" /> Generate code</>}
            </button>
          </div>
        </form>
      ) : (
        <form onSubmit={submitOtp} className="space-y-4">
          <div className="rounded-xl bg-amber-50 border border-amber-200 px-4 py-3 text-xs text-amber-800">
            <p className="font-semibold">Reference {otpData?.referenceCode}</p>
            <p className="mt-1">{otpData?.message || "A verification code was generated."}</p>
          </div>

          {otpData?.demoOtp && (
            <div className="rounded-xl bg-[#3d1209] text-white px-4 py-3 flex items-center justify-between gap-3">
              <div>
                <p className="text-[10px] uppercase tracking-wide text-amber-300/70">Demo verification code</p>
                <p className="font-mono text-xl font-bold tracking-[0.3em]">{otpData.demoOtp}</p>
              </div>
              <button type="button" onClick={() => setOtp(otpData.demoOtp)} className="text-xs font-semibold bg-white/15 hover:bg-white/25 px-3 py-1.5 rounded-lg">
                Use code
              </button>
            </div>
          )}

          <Field label="Verification code">
            <input className={`${inputClass} font-mono tracking-[0.3em] text-center text-lg`} value={otp} onChange={(e) => setOtp(e.target.value)} maxLength={6} placeholder="000000" />
          </Field>

          {error && <p className="text-xs text-red-600 bg-red-50 rounded-lg px-3 py-2">{error}</p>}

          <div className="flex gap-3 pt-1">
            <button type="button" onClick={() => setStep("form")} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">
              Back
            </button>
            <button type="submit" disabled={busy} className="flex-1 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-2.5 rounded-xl text-sm flex items-center justify-center gap-2 disabled:opacity-60">
              {busy ? <><Spinner /> Verifying...</> : <><HiShieldCheck className="w-4 h-4" /> Confirm code</>}
            </button>
          </div>
        </form>
      )}
    </Modal>
  );
}

function DecisionModal({ request, action, onClose, onDone }) {
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const approving = action === "approve";

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api.post(`/unlock/requests/${request.id}/${action}`, { note: note.trim() || null });
      onDone(`Request ${request.referenceCode} ${approving ? "approved" : "rejected"}.`);
    } catch (err) {
      setError(err.response?.data?.message || "Could not record the decision.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal
      icon={approving ? HiCheckCircle : HiExclamationCircle}
      title={approving ? "Approve request" : "Reject request"}
      subtitle={`${request.customerName} · ${request.accountNo}`}
      onClose={onClose}
    >
      <form onSubmit={submit} className="space-y-4">
        <div className="rounded-xl bg-gray-50 border border-gray-100 px-4 py-3 text-xs text-gray-600">
          <p><span className="font-semibold">Type:</span> {request.requestType}</p>
          <p className="mt-1"><span className="font-semibold">Branch:</span> {request.branchCode || "—"}</p>
          <p className="mt-1"><span className="font-semibold">Requested by:</span> {request.requestedBy}</p>
          <p className="mt-1"><span className="font-semibold">Reason:</span> {request.reason}</p>
        </div>
        <Field label="Decision note (optional)">
          <textarea className={inputClass} rows={3} value={note} onChange={(e) => setNote(e.target.value)} placeholder={approving ? "Identity verified; account reactivated." : "Explain why this request is rejected."} />
        </Field>
        {error && <p className="text-xs text-red-600 bg-red-50 rounded-lg px-3 py-2">{error}</p>}
        <div className="flex gap-3 pt-1">
          <button type="button" onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">
            Cancel
          </button>
          <button
            type="submit"
            disabled={busy}
            className={`flex-1 text-white font-semibold py-2.5 rounded-xl text-sm flex items-center justify-center gap-2 disabled:opacity-60 ${approving ? "bg-emerald-600 hover:bg-emerald-700" : "bg-red-600 hover:bg-red-700"}`}
          >
            {busy ? <><Spinner /> Saving...</> : approving ? "Approve request" : "Reject request"}
          </button>
        </div>
      </form>
    </Modal>
  );
}
