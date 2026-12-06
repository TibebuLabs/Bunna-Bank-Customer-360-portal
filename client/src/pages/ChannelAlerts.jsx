import { useCallback, useEffect, useMemo, useState } from "react";
import {
  HiBellAlert, HiExclamationTriangle, HiSignal, HiShieldExclamation,
  HiCheckCircle, HiXCircle, HiClock, HiCog6Tooth, HiPlus,
  HiMagnifyingGlass, HiPaperAirplane, HiBolt, HiServerStack,
} from "react-icons/hi2";
import api from "../api/axios";
import {
  Badge, PageHeader, StatCard, RefreshButton, Spinner,
  ErrorBanner, SuccessBanner, EmptyState, Field, inputClass, Modal,
} from "../components/AdminBits";

const CHANNELS = ["ATM", "POS", "MOBILE", "ONLINE", "USSD", "BRANCH", "AGENT", "CARD", "API", "SWIFT", "SYSTEM"];
const EVENT_TYPES = [
  "TXN_FAILED", "TXN_DECLINED", "TXN_TIMEOUT", "TXN_REVERSED", "SYSTEM_ERROR",
  "AUTH_FAILURE", "LIMIT_EXCEEDED", "INSUFFICIENT_FUNDS", "NETWORK_ERROR",
  "FRAUD_SUSPECTED", "DUPLICATE_TXN", "PROVIDER_ERROR", "OTHER",
];
const SEVERITIES = ["INFO", "LOW", "MEDIUM", "HIGH", "CRITICAL"];
const STATUSES = ["OPEN", "ACKNOWLEDGED", "ESCALATED", "RESOLVED"];

const SEVERITY_TONE = { INFO: "sky", LOW: "gray", MEDIUM: "amber", HIGH: "red", CRITICAL: "red" };
const STATUS_TONE = { OPEN: "amber", ACKNOWLEDGED: "blue", ESCALATED: "red", RESOLVED: "green" };
const EVENT_STATUS_TONE = { RECEIVED: "slate", MATCHED: "blue", NOTIFIED: "green", DUPLICATE: "gray", IGNORED: "gray", FAILED: "red" };
const CHANNEL_TONE = {
  ATM: "amber", POS: "violet", MOBILE: "blue", ONLINE: "sky", USSD: "slate",
  BRANCH: "green", AGENT: "sky", CARD: "red", API: "gray", SWIFT: "red", SYSTEM: "gray",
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

function money(value, currency = "ETB") {
  if (value == null) return "—";
  return `${currency} ${Number(value).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

export default function ChannelAlerts() {
  const user = readUser();
  const canManage = can(user, "alert:manage");
  const canManageRules = can(user, "alert:rule:manage");

  const [tab, setTab] = useState("alerts");
  const [alerts, setAlerts] = useState([]);
  const [events, setEvents] = useState([]);
  const [rules, setRules] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [selected, setSelected] = useState(null);
  const [resolveTarget, setResolveTarget] = useState(null);
  const [showSimulate, setShowSimulate] = useState(false);
  const [ruleModal, setRuleModal] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [alertRes, eventRes, ruleRes, statRes] = await Promise.all([
        api.get("/alerts", { params: { limit: 200 } }),
        api.get("/alerts/events", { params: { limit: 200 } }),
        api.get("/alerts/rules"),
        api.get("/alerts/stats"),
      ]);
      setAlerts(alertRes.data || []);
      setEvents(eventRes.data || []);
      setRules(ruleRes.data || []);
      setStats(statRes.data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load channel alerts.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const act = async (id, action, note) => {
    setError("");
    try {
      await api.post(`/alerts/${id}/${action}`, note !== undefined ? { note } : {});
      setNotice(`Alert ${action} completed.`);
      setResolveTarget(null);
      setSelected(null);
      load();
    } catch (err) {
      setError(err.response?.data?.message || `Could not ${action} this alert.`);
    }
  };

  const resend = async (alert) => {
    try {
      await api.post(`/alerts/${alert.id}/notify`, null, { params: { customer: true, operations: true } });
      setNotice(`Notifications re-sent for ${alert.reference}.`);
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Could not resend notifications.");
    }
  };

  return (
    <div>
      <PageHeader
        icon={HiBellAlert}
        title="Channel Alerts"
        subtitle="Track transaction failures and errors across every bank channel, alert customers, and notify operations."
      >
        <RefreshButton onClick={load} loading={loading} />
        {canManage && (
          <button onClick={() => setShowSimulate(true)}
            className="flex items-center gap-2 bg-[#3d1209] hover:bg-[#5a1b0e] text-white text-sm font-semibold px-3.5 py-2 rounded-xl">
            <HiBolt className="w-4 h-4" /> Simulate event
          </button>
        )}
      </PageHeader>

      <ErrorBanner message={error} onClose={() => setError("")} />
      <SuccessBanner message={notice} />

      <div className="grid grid-cols-2 lg:grid-cols-5 gap-3 mb-6">
        <StatCard icon={HiExclamationTriangle} label="Open alerts" value={stats?.open ?? "—"} tone="amber" />
        <StatCard icon={HiShieldExclamation} label="Critical" value={stats?.critical ?? "—"} tone="red" />
        <StatCard icon={HiSignal} label="Today" value={stats?.today ?? "—"} tone="blue" />
        <StatCard icon={HiPaperAirplane} label="Customer notified" value={stats?.customerNotified ?? "—"} tone="green" />
        <StatCard icon={HiServerStack} label="Notify rate" value={stats?.notificationRate != null ? `${stats.notificationRate}%` : "—"} tone="violet" />
      </div>

      <div className="flex flex-wrap gap-1.5 mb-4">
        {[
          { key: "alerts", label: "Alerts", icon: HiBellAlert, count: alerts.length },
          { key: "events", label: "Channel events", icon: HiSignal, count: events.length },
          { key: "rules", label: "Alert rules", icon: HiCog6Tooth, count: rules.length },
        ].map(({ key, label, icon: Icon, count }) => (
          <button key={key} onClick={() => setTab(key)}
            className={`flex items-center gap-1.5 text-xs font-semibold px-3.5 py-2 rounded-full border transition-colors ${
              tab === key
                ? "bg-[#3d1209] text-white border-[#3d1209]"
                : "bg-white text-gray-500 border-gray-200 hover:border-amber-300 hover:text-[#3d1209]"
            }`}>
            <Icon className="w-3.5 h-3.5" /> {label}
            <span className={`text-[10px] px-1.5 py-0.5 rounded-full ${tab === key ? "bg-white/20" : "bg-gray-100"}`}>{count}</span>
          </button>
        ))}
      </div>

      {loading ? (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm flex items-center justify-center gap-3 py-16 text-gray-400 text-sm">
          <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
          Loading alerts...
        </div>
      ) : tab === "alerts" ? (
        <AlertList alerts={alerts} canManage={canManage}
          onView={setSelected} onAct={act} onResolve={setResolveTarget} onResend={resend} />
      ) : tab === "events" ? (
        <EventList events={events} />
      ) : (
        <RuleList rules={rules} canManage={canManageRules} onToggle={async (rule) => {
          try {
            await api.patch(`/alerts/rules/${rule.id}/toggle`, null, { params: { active: !rule.active } });
            setNotice(`Rule ${rule.code} ${rule.active ? "disabled" : "enabled"}.`);
            load();
          } catch (err) {
            setError(err.response?.data?.message || "Could not update the rule.");
          }
        }} onEdit={setRuleModal} onCreate={() => setRuleModal({})} />
      )}

      {selected && (
        <AlertDetail alert={selected} canManage={canManage} onClose={() => setSelected(null)}
          onAct={act} onResolve={setResolveTarget} onResend={resend} />
      )}

      {resolveTarget && (
        <ResolveModal alert={resolveTarget} onClose={() => setResolveTarget(null)}
          onSubmit={(note) => act(resolveTarget.id, "resolve", note)} />
      )}

      {showSimulate && (
        <SimulateModal onClose={() => setShowSimulate(false)}
          onDone={(result) => {
            setShowSimulate(false);
            setNotice(`Event ${result.eventRef} processed → ${result.alertReference || "no alert"} (${result.severity}).`);
            load();
          }}
          onError={setError} />
      )}

      {ruleModal && (
        <RuleModal rule={ruleModal.code ? ruleModal : null} onClose={() => setRuleModal(null)}
          onSaved={(code) => { setRuleModal(null); setNotice(`Rule ${code} saved.`); load(); }}
          onError={setError} />
      )}
    </div>
  );
}

function AlertList({ alerts, canManage, onView, onAct, onResolve, onResend }) {
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("");
  const [severity, setSeverity] = useState("");
  const [channel, setChannel] = useState("");

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return alerts.filter((a) => {
      if (status && a.status !== status) return false;
      if (severity && a.severity !== severity) return false;
      if (channel && a.channel !== channel) return false;
      if (!q) return true;
      return [a.reference, a.customerName, a.accountNo, a.phone, a.errorCode, a.summary, a.eventRef]
        .filter(Boolean).some((v) => String(v).toLowerCase().includes(q));
    });
  }, [alerts, query, status, severity, channel]);

  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
      <div className="flex flex-wrap items-center gap-2 px-5 py-4 border-b border-gray-100">
        <div className="flex items-center gap-2 border border-gray-200 rounded-xl px-3 py-1.5 flex-1 min-w-[220px]">
          <HiMagnifyingGlass className="w-4 h-4 text-gray-400" />
          <input value={query} onChange={(e) => setQuery(e.target.value)}
            placeholder="Search reference, customer, account, error..."
            className="text-sm outline-none bg-transparent w-full" />
        </div>
        <select value={status} onChange={(e) => setStatus(e.target.value)} className="text-xs border border-gray-200 rounded-xl px-3 py-2 bg-white text-gray-600">
          <option value="">All statuses</option>
          {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
        </select>
        <select value={severity} onChange={(e) => setSeverity(e.target.value)} className="text-xs border border-gray-200 rounded-xl px-3 py-2 bg-white text-gray-600">
          <option value="">All severities</option>
          {SEVERITIES.map((s) => <option key={s} value={s}>{s}</option>)}
        </select>
        <select value={channel} onChange={(e) => setChannel(e.target.value)} className="text-xs border border-gray-200 rounded-xl px-3 py-2 bg-white text-gray-600">
          <option value="">All channels</option>
          {CHANNELS.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>
      </div>

      {filtered.length === 0 ? (
        <EmptyState icon={HiBellAlert} title="No alerts match" subtitle="Simulate a channel event or adjust the filters." />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
              <tr>
                <th className="px-4 py-3 font-semibold">Alert</th>
                <th className="px-4 py-3 font-semibold">Channel / Event</th>
                <th className="px-4 py-3 font-semibold">Customer</th>
                <th className="px-4 py-3 font-semibold">Severity</th>
                <th className="px-4 py-3 font-semibold">Status</th>
                <th className="px-4 py-3 font-semibold">Notified</th>
                <th className="px-4 py-3 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {filtered.map((a) => (
                <tr key={a.id} className="hover:bg-gray-50/60 align-top">
                  <td className="px-4 py-3">
                    <button onClick={() => onView(a)} className="font-mono text-[11px] text-[#3d1209] hover:underline">{a.reference}</button>
                    <p className="text-[11px] text-gray-400 mt-0.5">{fmt(a.createdAt)}</p>
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <Badge tone={CHANNEL_TONE[a.channel] || "gray"}>{a.channel}</Badge>
                      <span className="text-[11px] text-gray-500">{a.eventType.replaceAll("_", " ")}</span>
                    </div>
                    <p className="text-[11px] text-gray-400 mt-0.5">{a.errorCode || "no error code"}</p>
                  </td>
                  <td className="px-4 py-3">
                    <p className="text-xs font-medium text-gray-700">{a.customerName || "Unknown customer"}</p>
                    <p className="text-[11px] text-gray-400 font-mono">{a.accountNo || a.phone || "unlinked"}</p>
                    <p className="text-[11px] text-gray-400 mt-0.5">{money(a.amount, a.currency)}</p>
                  </td>
                  <td className="px-4 py-3"><Badge tone={SEVERITY_TONE[a.severity] || "gray"}>{a.severity}</Badge></td>
                  <td className="px-4 py-3"><Badge tone={STATUS_TONE[a.status] || "gray"}>{a.status}</Badge></td>
                  <td className="px-4 py-3">
                    <div className="flex flex-col gap-1 text-[11px]">
                      <span className={a.customerNotified ? "text-green-600" : "text-gray-400"}>
                        {a.customerNotified ? "✓ Customer SMS" : "— Customer"}
                      </span>
                      <span className={a.operationsNotified ? "text-green-600" : "text-gray-400"}>
                        {a.operationsNotified ? "✓ Operations SMS" : "— Operations"}
                      </span>
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap justify-end gap-1">
                      <button onClick={() => onView(a)} className="text-[11px] font-semibold text-gray-500 hover:text-[#3d1209] px-2 py-1 rounded-lg hover:bg-gray-100">View</button>
                      {canManage && a.status !== "RESOLVED" && (
                        <>
                          {a.status === "OPEN" && (
                            <button onClick={() => onAct(a.id, "acknowledge")} className="text-[11px] font-semibold text-blue-600 hover:bg-blue-50 px-2 py-1 rounded-lg">Ack</button>
                          )}
                          <button onClick={() => onAct(a.id, "escalate")} className="text-[11px] font-semibold text-red-600 hover:bg-red-50 px-2 py-1 rounded-lg">Escalate</button>
                          <button onClick={() => onResolve(a)} className="text-[11px] font-semibold text-green-600 hover:bg-green-50 px-2 py-1 rounded-lg">Resolve</button>
                        </>
                      )}
                      {canManage && (
                        <button onClick={() => onResend(a)} className="text-[11px] font-semibold text-amber-700 hover:bg-amber-50 px-2 py-1 rounded-lg">Notify</button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function EventList({ events }) {
  const [query, setQuery] = useState("");
  const [channel, setChannel] = useState("");
  const [eventType, setEventType] = useState("");

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return events.filter((e) => {
      if (channel && e.channel !== channel) return false;
      if (eventType && e.eventType !== eventType) return false;
      if (!q) return true;
      return [e.eventRef, e.customerName, e.accountNo, e.errorCode, e.errorMessage, e.txnRef, e.source]
        .filter(Boolean).some((v) => String(v).toLowerCase().includes(q));
    });
  }, [events, query, channel, eventType]);

  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
      <div className="flex flex-wrap items-center gap-2 px-5 py-4 border-b border-gray-100">
        <div className="flex items-center gap-2 border border-gray-200 rounded-xl px-3 py-1.5 flex-1 min-w-[220px]">
          <HiMagnifyingGlass className="w-4 h-4 text-gray-400" />
          <input value={query} onChange={(e) => setQuery(e.target.value)}
            placeholder="Search event ref, account, error, transaction ref..."
            className="text-sm outline-none bg-transparent w-full" />
        </div>
        <select value={channel} onChange={(e) => setChannel(e.target.value)} className="text-xs border border-gray-200 rounded-xl px-3 py-2 bg-white text-gray-600">
          <option value="">All channels</option>
          {CHANNELS.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>
        <select value={eventType} onChange={(e) => setEventType(e.target.value)} className="text-xs border border-gray-200 rounded-xl px-3 py-2 bg-white text-gray-600">
          <option value="">All event types</option>
          {EVENT_TYPES.map((t) => <option key={t} value={t}>{t.replaceAll("_", " ")}</option>)}
        </select>
      </div>

      {filtered.length === 0 ? (
        <EmptyState icon={HiSignal} title="No channel events" subtitle="The switch, mobile app and API gateway feed will appear here." />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
              <tr>
                <th className="px-4 py-3 font-semibold">Event</th>
                <th className="px-4 py-3 font-semibold">Channel</th>
                <th className="px-4 py-3 font-semibold">Customer / account</th>
                <th className="px-4 py-3 font-semibold">Amount</th>
                <th className="px-4 py-3 font-semibold">Error</th>
                <th className="px-4 py-3 font-semibold">Status</th>
                <th className="px-4 py-3 font-semibold">Alert</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {filtered.map((e) => (
                <tr key={e.id} className="hover:bg-gray-50/60 align-top">
                  <td className="px-4 py-3">
                    <p className="font-mono text-[11px] text-gray-700">{e.eventRef}</p>
                    <p className="text-[11px] text-gray-400 mt-0.5">{fmt(e.occurredAt)}</p>
                    <p className="text-[10px] text-gray-400">{e.source}</p>
                  </td>
                  <td className="px-4 py-3">
                    <Badge tone={CHANNEL_TONE[e.channel] || "gray"}>{e.channel}</Badge>
                    <p className="text-[11px] text-gray-500 mt-1">{e.eventType.replaceAll("_", " ")}</p>
                  </td>
                  <td className="px-4 py-3">
                    <p className="text-xs font-medium text-gray-700">{e.customerName || "Unlinked"}</p>
                    <p className="text-[11px] text-gray-400 font-mono">{e.accountNo || e.phone || "—"}</p>
                    <p className="text-[11px] text-gray-400">Branch {e.branchCode || "—"}</p>
                  </td>
                  <td className="px-4 py-3 text-xs text-gray-600">{money(e.amount, e.currency)}</td>
                  <td className="px-4 py-3 max-w-[220px]">
                    <p className="font-mono text-[11px] text-gray-700">{e.errorCode || "—"}</p>
                    <p className="text-[11px] text-gray-400 line-clamp-2" title={e.errorMessage}>{e.errorMessage}</p>
                  </td>
                  <td className="px-4 py-3"><Badge tone={EVENT_STATUS_TONE[e.status] || "gray"}>{e.status}</Badge></td>
                  <td className="px-4 py-3 text-[11px] font-mono text-gray-500">{e.alertReference || "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function RuleList({ rules, canManage, onToggle, onEdit, onCreate }) {
  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between">
        <p className="text-xs text-gray-500">
          Rules are evaluated by priority. The first active rule whose channel, event type, amount and error pattern match wins.
        </p>
        {canManage && (
          <button onClick={onCreate} className="flex items-center gap-2 bg-[#3d1209] hover:bg-[#5a1b0e] text-white text-xs font-semibold px-3 py-2 rounded-xl">
            <HiPlus className="w-3.5 h-3.5" /> New rule
          </button>
        )}
      </div>
      {rules.length === 0 ? (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm">
          <EmptyState icon={HiCog6Tooth} title="No alert rules" subtitle="Create a rule to route channel failures." />
        </div>
      ) : (
        <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
          {rules.map((rule) => (
            <div key={rule.id} className={`bg-white rounded-2xl border shadow-sm overflow-hidden ${rule.active ? "border-gray-100" : "border-gray-200 opacity-70"}`}>
              <div className="flex items-start justify-between gap-3 px-5 py-4 border-b border-gray-100">
                <div>
                  <div className="flex items-center gap-2">
                    <p className="font-semibold text-gray-800 text-sm">{rule.name}</p>
                    <Badge tone={SEVERITY_TONE[rule.severity] || "gray"}>{rule.severity}</Badge>
                  </div>
                  <p className="text-[11px] font-mono text-gray-400 mt-0.5">{rule.code}</p>
                </div>
                <div className="flex items-center gap-1">
                  {canManage && (
                    <>
                      <button onClick={() => onEdit(rule)} className="text-[11px] font-semibold text-gray-500 hover:text-[#3d1209] px-2 py-1 rounded-lg hover:bg-gray-100">Edit</button>
                      <button onClick={() => onToggle(rule)} className="text-[11px] font-semibold text-amber-700 hover:bg-amber-50 px-2 py-1 rounded-lg">
                        {rule.active ? "Disable" : "Enable"}
                      </button>
                    </>
                  )}
                </div>
              </div>
              <div className="p-5 space-y-3">
                <div className="flex flex-wrap gap-1.5">
                  <Badge tone="sky">{rule.channel || "ANY channel"}</Badge>
                  <Badge tone="violet">{rule.eventType ? rule.eventType.replaceAll("_", " ") : "ANY event"}</Badge>
                  <Badge tone="gray">priority {rule.priority}</Badge>
                  <Badge tone="amber">cooldown {rule.cooldownMinutes}m</Badge>
                </div>
                <div className="grid grid-cols-2 gap-3 text-[11px]">
                  <div>
                    <span className="text-gray-400">Amount range</span>
                    <p className="text-gray-700">
                      {rule.minAmount != null ? money(rule.minAmount) : "no minimum"} → {rule.maxAmount != null ? money(rule.maxAmount) : "no maximum"}
                    </p>
                  </div>
                  <div>
                    <span className="text-gray-400">Error pattern</span>
                    <p className="text-gray-700 font-mono">{rule.errorCodePattern || "any"}</p>
                  </div>
                  <div>
                    <span className="text-gray-400">Customer SMS</span>
                    <p className={rule.notifyCustomer ? "text-green-600 font-semibold" : "text-gray-400"}>{rule.notifyCustomer ? "Yes" : "No"}</p>
                  </div>
                  <div>
                    <span className="text-gray-400">Operations SMS</span>
                    <p className={rule.notifyOperations ? "text-green-600 font-semibold" : "text-gray-400"}>{rule.notifyOperations ? "Yes" : "No"}</p>
                  </div>
                </div>
                {rule.description && <p className="text-[11px] text-gray-500 leading-relaxed">{rule.description}</p>}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function AlertDetail({ alert, canManage, onClose, onAct, onResolve, onResend }) {
  return (
    <Modal icon={HiBellAlert} title={alert.reference} subtitle={`${alert.channel} · ${alert.eventType.replaceAll("_", " ")}`} onClose={onClose} wide>
      <div className="space-y-4">
        <div className="flex flex-wrap gap-1.5">
          <Badge tone={SEVERITY_TONE[alert.severity] || "gray"}>{alert.severity}</Badge>
          <Badge tone={STATUS_TONE[alert.status] || "gray"}>{alert.status}</Badge>
          <Badge tone={CHANNEL_TONE[alert.channel] || "gray"}>{alert.channel}</Badge>
          <Badge tone="violet">{alert.ruleCode || "fallback"}</Badge>
        </div>

        <p className="text-sm text-gray-700 bg-gray-50 border border-gray-100 rounded-xl px-4 py-3">{alert.summary}</p>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
          <Detail label="Customer" value={alert.customerName || "Unknown"} />
          <Detail label="Account" value={alert.accountNo || "—"} mono />
          <Detail label="Phone" value={alert.phone || "—"} mono />
          <Detail label="Branch" value={alert.branchCode || "—"} />
          <Detail label="Amount" value={money(alert.amount, alert.currency)} />
          <Detail label="Error code" value={alert.errorCode || "—"} mono />
          <Detail label="Error message" value={alert.errorMessage || "—"} />
          <Detail label="Event ref" value={alert.eventRef} mono />
          <Detail label="Created" value={fmt(alert.createdAt)} />
          <Detail label="Updated" value={fmt(alert.updatedAt)} />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div className="rounded-xl border border-gray-100 bg-white px-4 py-3">
            <p className="text-[10px] uppercase tracking-wide text-gray-400 font-semibold mb-1">Customer notification</p>
            <p className={`text-xs font-semibold ${alert.customerNotified ? "text-green-600" : "text-gray-400"}`}>
              {alert.customerNotified ? "Delivered to customer queue" : "Not sent"}
            </p>
            <p className="text-[11px] text-gray-400 font-mono mt-1">{alert.customerSmsId ? `SMS #${alert.customerSmsId}` : "—"}</p>
          </div>
          <div className="rounded-xl border border-gray-100 bg-white px-4 py-3">
            <p className="text-[10px] uppercase tracking-wide text-gray-400 font-semibold mb-1">Operations notification</p>
            <p className={`text-xs font-semibold ${alert.operationsNotified ? "text-green-600" : "text-gray-400"}`}>
              {alert.operationsNotified ? "Delivered to operations queue" : "Not sent"}
            </p>
            <p className="text-[11px] text-gray-400 font-mono mt-1">{alert.operationsSmsId ? `SMS #${alert.operationsSmsId}` : "—"}</p>
          </div>
        </div>

        {(alert.acknowledgedBy || alert.resolvedBy || alert.resolutionNote) && (
          <div className="rounded-xl border border-amber-100 bg-amber-50 px-4 py-3 text-xs text-amber-800 space-y-1">
            {alert.acknowledgedBy && <p>Acknowledged by <span className="font-semibold">{alert.acknowledgedBy}</span> · {fmt(alert.acknowledgedAt)}</p>}
            {alert.resolvedBy && <p>Resolved by <span className="font-semibold">{alert.resolvedBy}</span> · {fmt(alert.resolvedAt)}</p>}
            {alert.resolutionNote && <p className="text-amber-700">Note: {alert.resolutionNote}</p>}
          </div>
        )}

        {canManage && alert.status !== "RESOLVED" && (
          <div className="flex flex-wrap gap-2 pt-1">
            {alert.status === "OPEN" && (
              <button onClick={() => { onAct(alert.id, "acknowledge"); onClose(); }}
                className="text-xs font-semibold text-blue-600 border border-blue-200 bg-blue-50 px-3 py-2 rounded-xl">Acknowledge</button>
            )}
            <button onClick={() => { onAct(alert.id, "escalate"); onClose(); }}
              className="text-xs font-semibold text-red-600 border border-red-200 bg-red-50 px-3 py-2 rounded-xl">Escalate</button>
            <button onClick={() => { onResolve(alert); onClose(); }}
              className="text-xs font-semibold text-green-600 border border-green-200 bg-green-50 px-3 py-2 rounded-xl">Resolve</button>
            <button onClick={() => onResend(alert)}
              className="text-xs font-semibold text-amber-700 border border-amber-200 bg-amber-50 px-3 py-2 rounded-xl">Resend notifications</button>
          </div>
        )}
      </div>
    </Modal>
  );
}

function Detail({ label, value, mono }) {
  return (
    <div>
      <p className="text-[10px] uppercase tracking-wide text-gray-400 font-semibold">{label}</p>
      <p className={`text-gray-700 mt-0.5 break-words ${mono ? "font-mono text-[11px]" : ""}`}>{value}</p>
    </div>
  );
}

function ResolveModal({ alert, onClose, onSubmit }) {
  const [note, setNote] = useState("");
  return (
    <Modal icon={HiCheckCircle} title="Resolve alert" subtitle={alert.reference} onClose={onClose}>
      <div className="space-y-4">
        <p className="text-xs text-gray-500">
          Record what fixed the issue. The resolution is stored in the audit trail with your username.
        </p>
        <Field label="Resolution note">
          <textarea className={inputClass} rows={4} value={note} onChange={(e) => setNote(e.target.value)}
            placeholder="e.g. Switch restarted and ATM tested successfully." />
        </Field>
        <div className="flex gap-3">
          <button onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">Cancel</button>
          <button onClick={() => onSubmit(note)} className="flex-1 bg-green-600 hover:bg-green-700 text-white font-semibold py-2.5 rounded-xl text-sm">Resolve alert</button>
        </div>
      </div>
    </Modal>
  );
}

function SimulateModal({ onClose, onDone, onError }) {
  const [form, setForm] = useState({
    channel: "ATM",
    eventType: "TXN_FAILED",
    accountNo: "1019501030289",
    amount: "2500",
    errorCode: "ATM_CASH_JAM",
    errorMessage: "Cash dispenser jammed",
    source: "DEMO_CONSOLE",
  });
  const [busy, setBusy] = useState(false);
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    onError("");
    try {
      const { data } = await api.post("/alerts/ingest", {
        channel: form.channel,
        eventType: form.eventType,
        accountNo: form.accountNo.trim() || null,
        amount: form.amount ? Number(form.amount) : null,
        errorCode: form.errorCode.trim() || null,
        errorMessage: form.errorMessage.trim() || null,
        source: form.source.trim() || "DEMO_CONSOLE",
        occurredAt: new Date().toISOString(),
        dedupeKey: `DEMO-${Date.now()}`,
      });
      onDone(data);
    } catch (err) {
      onError(err.response?.data?.message || "Could not ingest the event.");
      setBusy(false);
    }
  };

  return (
    <Modal icon={HiBolt} title="Simulate channel event" subtitle="Feeds the real alert pipeline" onClose={onClose} wide>
      <form onSubmit={submit} className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Field label="Channel">
            <select className={inputClass} value={form.channel} onChange={set("channel")}>
              {CHANNELS.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Field>
          <Field label="Event type">
            <select className={inputClass} value={form.eventType} onChange={set("eventType")}>
              {EVENT_TYPES.map((t) => <option key={t} value={t}>{t.replaceAll("_", " ")}</option>)}
            </select>
          </Field>
          <Field label="Account number" hint="The customer and branch are resolved automatically.">
            <input className={inputClass} value={form.accountNo} onChange={set("accountNo")} placeholder="e.g. 1019501030289" />
          </Field>
          <Field label="Amount (ETB)">
            <input type="number" className={inputClass} value={form.amount} onChange={set("amount")} placeholder="2500" />
          </Field>
          <Field label="Error code">
            <input className={inputClass} value={form.errorCode} onChange={set("errorCode")} placeholder="ATM_CASH_JAM" />
          </Field>
          <Field label="Source">
            <input className={inputClass} value={form.source} onChange={set("source")} placeholder="DEMO_CONSOLE" />
          </Field>
        </div>
        <Field label="Error message">
          <textarea className={inputClass} rows={2} value={form.errorMessage} onChange={set("errorMessage")} />
        </Field>
        <div className="flex gap-3">
          <button type="button" onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">Cancel</button>
          <button type="submit" disabled={busy} className="flex-1 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-2.5 rounded-xl text-sm flex items-center justify-center gap-2 disabled:opacity-60">
            {busy ? <><Spinner /> Processing...</> : <><HiBolt className="w-4 h-4" /> Ingest event</>}
          </button>
        </div>
      </form>
    </Modal>
  );
}

function RuleModal({ rule, onClose, onSaved, onError }) {
  const [form, setForm] = useState({
    code: rule?.code || "",
    name: rule?.name || "",
    channel: rule?.channel || "ANY",
    eventType: rule?.eventType || "ANY",
    minAmount: rule?.minAmount ?? "",
    maxAmount: rule?.maxAmount ?? "",
    errorCodePattern: rule?.errorCodePattern || "",
    severity: rule?.severity || "MEDIUM",
    notifyCustomer: rule?.notifyCustomer ?? true,
    notifyOperations: rule?.notifyOperations ?? true,
    operationsPhone: rule?.operationsPhone || "",
    customerTemplateCode: rule?.customerTemplateCode || "",
    operationsTemplateCode: rule?.operationsTemplateCode || "",
    priority: rule?.priority ?? 100,
    cooldownMinutes: rule?.cooldownMinutes ?? 15,
    active: rule?.active ?? true,
    description: rule?.description || "",
  });
  const [busy, setBusy] = useState(false);
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    onError("");
    const payload = {
      ...form,
      channel: form.channel === "ANY" ? null : form.channel,
      eventType: form.eventType === "ANY" ? null : form.eventType,
      minAmount: form.minAmount === "" ? null : Number(form.minAmount),
      maxAmount: form.maxAmount === "" ? null : Number(form.maxAmount),
      priority: Number(form.priority),
      cooldownMinutes: Number(form.cooldownMinutes),
      operationsPhone: form.operationsPhone.trim() || null,
      customerTemplateCode: form.customerTemplateCode.trim() || null,
      operationsTemplateCode: form.operationsTemplateCode.trim() || null,
      errorCodePattern: form.errorCodePattern.trim() || null,
      description: form.description.trim() || null,
      notifyCustomer: !!form.notifyCustomer,
      notifyOperations: !!form.notifyOperations,
      active: !!form.active,
    };
    try {
      const { data } = rule
        ? await api.put(`/alerts/rules/${rule.id}`, payload)
        : await api.post("/alerts/rules", payload);
      onSaved(data.code);
    } catch (err) {
      onError(err.response?.data?.message || "Could not save the rule.");
      setBusy(false);
    }
  };

  return (
    <Modal icon={HiCog6Tooth} title={rule ? "Edit alert rule" : "New alert rule"} subtitle="Match failures and decide who is notified" onClose={onClose} wide>
      <form onSubmit={submit} className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Field label="Code">
            <input className={inputClass} value={form.code} onChange={set("code")} disabled={!!rule} placeholder="ATM_FAILURE" />
          </Field>
          <Field label="Name">
            <input className={inputClass} value={form.name} onChange={set("name")} placeholder="ATM transaction failure" />
          </Field>
          <Field label="Channel">
            <select className={inputClass} value={form.channel} onChange={set("channel")}>
              <option value="ANY">Any channel</option>
              {CHANNELS.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Field>
          <Field label="Event type">
            <select className={inputClass} value={form.eventType} onChange={set("eventType")}>
              <option value="ANY">Any event</option>
              {EVENT_TYPES.map((t) => <option key={t} value={t}>{t.replaceAll("_", " ")}</option>)}
            </select>
          </Field>
          <Field label="Minimum amount (ETB)">
            <input type="number" className={inputClass} value={form.minAmount} onChange={set("minAmount")} placeholder="optional" />
          </Field>
          <Field label="Maximum amount (ETB)">
            <input type="number" className={inputClass} value={form.maxAmount} onChange={set("maxAmount")} placeholder="optional" />
          </Field>
          <Field label="Error code regex" hint="Example: ATM_.* or FRAUD.*">
            <input className={inputClass} value={form.errorCodePattern} onChange={set("errorCodePattern")} placeholder="optional" />
          </Field>
          <Field label="Severity">
            <select className={inputClass} value={form.severity} onChange={set("severity")}>
              {SEVERITIES.map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </Field>
          <Field label="Priority" hint="Lower number is evaluated first.">
            <input type="number" className={inputClass} value={form.priority} onChange={set("priority")} />
          </Field>
          <Field label="Cooldown (minutes)" hint="Suppress duplicate alerts for the same account/rule.">
            <input type="number" className={inputClass} value={form.cooldownMinutes} onChange={set("cooldownMinutes")} />
          </Field>
          <Field label="Operations phone" hint="Blank uses the configured default.">
            <input className={inputClass} value={form.operationsPhone} onChange={set("operationsPhone")} placeholder="0911000001" />
          </Field>
          <Field label="Customer template">
            <input className={inputClass} value={form.customerTemplateCode} onChange={set("customerTemplateCode")} placeholder="TXN_FAILED_CUSTOMER" />
          </Field>
          <Field label="Operations template">
            <input className={inputClass} value={form.operationsTemplateCode} onChange={set("operationsTemplateCode")} placeholder="TXN_FAILED_OPS" />
          </Field>
        </div>
        <Field label="Description">
          <textarea className={inputClass} rows={2} value={form.description} onChange={set("description")} />
        </Field>
        <div className="flex flex-wrap gap-4">
          <label className="flex items-center gap-2 text-xs font-semibold text-gray-600">
            <input type="checkbox" checked={!!form.notifyCustomer} onChange={(e) => setForm((f) => ({ ...f, notifyCustomer: e.target.checked }))} />
            Notify customer by SMS
          </label>
          <label className="flex items-center gap-2 text-xs font-semibold text-gray-600">
            <input type="checkbox" checked={!!form.notifyOperations} onChange={(e) => setForm((f) => ({ ...f, notifyOperations: e.target.checked }))} />
            Notify operations by SMS
          </label>
          <label className="flex items-center gap-2 text-xs font-semibold text-gray-600">
            <input type="checkbox" checked={!!form.active} onChange={(e) => setForm((f) => ({ ...f, active: e.target.checked }))} />
            Rule active
          </label>
        </div>
        <div className="flex gap-3">
          <button type="button" onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">Cancel</button>
          <button type="submit" disabled={busy} className="flex-1 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-2.5 rounded-xl text-sm flex items-center justify-center gap-2 disabled:opacity-60">
            {busy ? <><Spinner /> Saving...</> : "Save rule"}
          </button>
        </div>
      </form>
    </Modal>
  );
}
