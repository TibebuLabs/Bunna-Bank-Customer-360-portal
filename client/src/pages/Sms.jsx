import { useCallback, useEffect, useMemo, useState } from "react";
import {
  HiChatBubbleLeftRight, HiPaperAirplane, HiDocumentText,
  HiCheckCircle, HiXCircle, HiClock, HiCurrencyDollar,
  HiPlus, HiMagnifyingGlass, HiChartBar, HiArrowPath,
  HiEye, HiNoSymbol, HiArrowUturnLeft, HiCalendarDays, HiUsers, HiBolt,
} from "react-icons/hi2";
import api from "../api/axios";
import {
  Badge, PageHeader, StatCard, RefreshButton, Spinner,
  ErrorBanner, SuccessBanner, EmptyState, Field, inputClass, Modal,
} from "../components/AdminBits";

const CATEGORIES = ["ALERT", "TRANSACTION", "OTP", "SERVICE", "MARKETING"];
const PRIORITIES = ["LOW", "NORMAL", "HIGH", "CRITICAL"];
const STATUSES = ["QUEUED", "SCHEDULED", "SENT", "DELIVERED", "FAILED", "RETRYING", "CANCELLED", "BLOCKED"];

const STATUS_TONE = {
  QUEUED: "amber",
  SCHEDULED: "violet",
  SENT: "blue",
  DELIVERED: "green",
  FAILED: "red",
  RETRYING: "amber",
  CANCELLED: "gray",
  BLOCKED: "gray",
};

const CATEGORY_TONE = {
  ALERT: "amber",
  TRANSACTION: "blue",
  OTP: "violet",
  SERVICE: "sky",
  MARKETING: "green",
};

const EVENT_TONE = {
  CREATED: "gray",
  SCHEDULED: "violet",
  QUEUED: "amber",
  DISPATCHED: "blue",
  SENT: "blue",
  DELIVERED: "green",
  FAILED: "red",
  RETRY_SCHEDULED: "amber",
  RETRY_EXHAUSTED: "red",
  CANCELLED: "gray",
  BLOCKED: "gray",
  CALLBACK_RECEIVED: "sky",
  INBOUND_RECEIVED: "sky",
  INBOUND_REPLY: "sky",
  OPT_OUT: "red",
  OPT_IN: "green",
  NOTE: "slate",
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

function money(value) {
  if (value == null) return "—";
  return `ETB ${Number(value).toFixed(2)}`;
}

export default function Sms() {
  const user = readUser();
  const canSend = can(user, "sms:send");
  const canManageTemplates = can(user, "sms:template:manage");

  const [tab, setTab] = useState("messages");
  const [messages, setMessages] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [stats, setStats] = useState(null);
  const [analytics, setAnalytics] = useState(null);
  const [optOuts, setOptOuts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [showTemplateModal, setShowTemplateModal] = useState(false);
  const [detail, setDetail] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [msgRes, tplRes, statRes, analyticsRes, optOutRes] = await Promise.all([
        api.get("/sms/messages", { params: { limit: 300 } }),
        api.get("/sms/templates"),
        api.get("/sms/stats"),
        api.get("/sms/analytics"),
        api.get("/sms/opt-outs"),
      ]);
      setMessages(msgRes.data || []);
      setTemplates(tplRes.data || []);
      setStats(statRes.data);
      setAnalytics(analyticsRes.data);
      setOptOuts(optOutRes.data || []);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load SMS data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const openDetail = async (message) => {
    setDetailLoading(true);
    setError("");
    try {
      const { data } = await api.get(`/sms/messages/${message.id}`);
      setDetail(data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load the message timeline.");
    } finally {
      setDetailLoading(false);
    }
  };

  const retry = async (message) => {
    try {
      await api.post(`/sms/messages/${message.id}/retry`);
      setNotice(`Message ${message.id} retried.`);
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Could not retry the message.");
    }
  };

  const cancel = async (message) => {
    try {
      await api.post(`/sms/messages/${message.id}/cancel`);
      setNotice(`Message ${message.id} cancelled.`);
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Could not cancel the message.");
    }
  };

  const restoreOptOut = async (optOut) => {
    try {
      await api.post(`/sms/opt-outs/${optOut.phone}/restore`);
      setNotice(`${optOut.phone} re-enabled for SMS alerts.`);
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Could not restore this number.");
    }
  };

  const onSent = (message) => {
    setNotice(message);
    setTab("messages");
    load();
  };

  return (
    <div>
      <PageHeader
        icon={HiChatBubbleLeftRight}
        title="SMS Center"
        subtitle="Send, schedule and track customer SMS across its full delivery lifecycle, with templates, retries and opt-outs."
      >
        <RefreshButton onClick={load} loading={loading} />
        {canManageTemplates && (
          <button onClick={() => setShowTemplateModal(true)}
            className="flex items-center gap-2 bg-white border border-gray-200 hover:border-amber-300 text-gray-600 hover:text-[#3d1209] text-sm font-medium px-3.5 py-2 rounded-xl transition-colors">
            <HiPlus className="w-4 h-4" /> Template
          </button>
        )}
      </PageHeader>

      <ErrorBanner message={error} onClose={() => setError("")} />
      <SuccessBanner message={notice} />

      <div className="grid grid-cols-2 lg:grid-cols-5 gap-3 mb-6">
        <StatCard icon={HiChatBubbleLeftRight} label="Messages" value={stats?.total ?? "—"} tone="blue" />
        <StatCard icon={HiCheckCircle} label="Delivered" value={stats?.delivered ?? "—"} tone="green" />
        <StatCard icon={HiXCircle} label="Failed" value={stats?.failed ?? "—"} tone="red" />
        <StatCard icon={HiClock} label="Scheduled / retrying" value={(stats?.scheduled ?? 0) + (stats?.retrying ?? 0)} tone="amber" />
        <StatCard icon={HiCurrencyDollar} label="Est. cost (ETB)" value={stats?.estimatedCost != null ? Number(stats.estimatedCost).toFixed(2) : "—"} tone="violet" />
      </div>

      <div className="flex flex-wrap gap-1.5 mb-4">
        {[
          { key: "messages", label: "Message log", icon: HiChatBubbleLeftRight },
          { key: "analytics", label: "Analytics", icon: HiChartBar },
          { key: "templates", label: "Templates", icon: HiDocumentText },
          ...(canSend ? [{ key: "send", label: "Send SMS", icon: HiPaperAirplane }] : []),
          { key: "preferences", label: "Opt-outs", icon: HiNoSymbol, count: optOuts.filter((o) => o.active).length },
        ].map(({ key, label, icon: Icon, count }) => (
          <button key={key} onClick={() => setTab(key)}
            className={`flex items-center gap-1.5 text-xs font-semibold px-3.5 py-2 rounded-full border transition-colors ${
              tab === key
                ? "bg-[#3d1209] text-white border-[#3d1209]"
                : "bg-white text-gray-500 border-gray-200 hover:border-amber-300 hover:text-[#3d1209]"
            }`}>
            <Icon className="w-3.5 h-3.5" /> {label}
            {count != null && count > 0 && (
              <span className={`text-[10px] px-1.5 py-0.5 rounded-full ${tab === key ? "bg-white/20" : "bg-red-100 text-red-600"}`}>{count}</span>
            )}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm flex items-center justify-center gap-3 py-16 text-gray-400 text-sm">
          <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
          Loading SMS data...
        </div>
      ) : tab === "messages" ? (
        <MessageLog messages={messages} canSend={canSend} onView={openDetail} onRetry={retry} onCancel={cancel} />
      ) : tab === "analytics" ? (
        <AnalyticsPanel analytics={analytics} />
      ) : tab === "templates" ? (
        <TemplateList templates={templates} />
      ) : tab === "preferences" ? (
        <OptOutList optOuts={optOuts} canSend={canSend} onRestore={restoreOptOut} />
      ) : (
        <SendForm templates={templates} onSent={onSent} onError={setError} />
      )}

      {showTemplateModal && canManageTemplates && (
        <CreateTemplateModal onClose={() => setShowTemplateModal(false)}
          onCreated={(code) => {
            setShowTemplateModal(false);
            setNotice(`Template ${code} created.`);
            load();
          }} />
      )}

      {(detail || detailLoading) && (
        <MessageDetail detail={detail} loading={detailLoading} canSend={canSend}
          onClose={() => setDetail(null)} onRetry={retry} onCancel={cancel} />
      )}
    </div>
  );
}

function MessageLog({ messages, canSend, onView, onRetry, onCancel }) {
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("");
  const [category, setCategory] = useState("");

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return messages.filter((m) => {
      if (status && m.status !== status) return false;
      if (category && m.category !== category) return false;
      if (!q) return true;
      return [m.toPhone, m.body, m.category, m.status, m.requestedBy, m.templateCode, m.batchId, m.customerNo, m.failureCode, m.error]
        .filter(Boolean).some((v) => String(v).toLowerCase().includes(q));
    });
  }, [messages, query, status, category]);

  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
      <div className="flex flex-wrap items-center gap-2 px-5 py-4 border-b border-gray-100">
        <div className="flex items-center gap-2 border border-gray-200 rounded-xl px-3 py-1.5 flex-1 min-w-[220px]">
          <HiMagnifyingGlass className="w-4 h-4 text-gray-400" />
          <input value={query} onChange={(e) => setQuery(e.target.value)}
            placeholder="Search phone, body, template, batch, error..."
            className="text-sm outline-none bg-transparent w-full" />
        </div>
        <select value={status} onChange={(e) => setStatus(e.target.value)} className="text-xs border border-gray-200 rounded-xl px-3 py-2 bg-white text-gray-600">
          <option value="">All statuses</option>
          {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
        </select>
        <select value={category} onChange={(e) => setCategory(e.target.value)} className="text-xs border border-gray-200 rounded-xl px-3 py-2 bg-white text-gray-600">
          <option value="">All categories</option>
          {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>
        <span className="text-[11px] text-gray-400">{filtered.length} of {messages.length}</span>
      </div>

      {filtered.length === 0 ? (
        <EmptyState icon={HiChatBubbleLeftRight} title="No messages found" subtitle="Send an SMS or adjust the filters." />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
              <tr>
                <th className="px-4 py-3 font-semibold">Recipient</th>
                <th className="px-4 py-3 font-semibold">Message</th>
                <th className="px-4 py-3 font-semibold">Category</th>
                <th className="px-4 py-3 font-semibold">Status</th>
                <th className="px-4 py-3 font-semibold">Attempts</th>
                <th className="px-4 py-3 font-semibold text-right">Cost</th>
                <th className="px-4 py-3 font-semibold">Created</th>
                <th className="px-4 py-3 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {filtered.map((m) => (
                <tr key={m.id} className="hover:bg-gray-50/60 align-top">
                  <td className="px-4 py-3">
                    <p className="font-mono text-xs text-gray-700 whitespace-nowrap">{m.toPhone}</p>
                    <p className="text-[10px] text-gray-400 mt-0.5">{m.customerNo || "unlinked"}</p>
                    {m.batchId && <p className="text-[10px] text-violet-500 font-mono mt-0.5">{m.batchId}</p>}
                  </td>
                  <td className="px-4 py-3 text-gray-600 max-w-sm">
                    <p className="line-clamp-2" title={m.body}>{m.body}</p>
                    <p className="text-[11px] text-gray-400 mt-0.5">
                      by {m.requestedBy || "—"} · {m.segments} seg · {m.priority || "NORMAL"}
                      {m.templateCode ? ` · ${m.templateCode}` : ""}
                    </p>
                    {m.error && <p className="text-[11px] text-red-500 mt-0.5 line-clamp-1" title={m.error}>{m.error}</p>}
                  </td>
                  <td className="px-4 py-3"><Badge tone={CATEGORY_TONE[m.category] || "gray"}>{m.category}</Badge></td>
                  <td className="px-4 py-3">
                    <Badge tone={STATUS_TONE[m.status] || "gray"}>{m.status}</Badge>
                    {m.status === "SCHEDULED" && m.nextAttemptAt && (
                      <p className="text-[10px] text-gray-400 mt-1">due {fmt(m.nextAttemptAt)}</p>
                    )}
                  </td>
                  <td className="px-4 py-3 text-xs text-gray-600">
                    {m.attempts}/{m.maxAttempts}
                    {m.failureCode && <p className="text-[10px] text-red-400 font-mono">{m.failureCode}</p>}
                  </td>
                  <td className="px-4 py-3 text-right font-mono text-xs text-gray-600">{money(m.cost)}</td>
                  <td className="px-4 py-3 text-xs text-gray-500 whitespace-nowrap">{fmt(m.createdAt)}</td>
                  <td className="px-4 py-3">
                    <div className="flex justify-end gap-1">
                      <button onClick={() => onView(m)} title="View timeline"
                        className="p-1.5 text-gray-400 hover:text-[#3d1209] hover:bg-gray-100 rounded-lg"><HiEye className="w-4 h-4" /></button>
                      {canSend && !["DELIVERED", "CANCELLED", "BLOCKED"].includes(m.status) && (
                        <button onClick={() => onRetry(m)} title="Retry"
                          className="p-1.5 text-amber-500 hover:text-amber-700 hover:bg-amber-50 rounded-lg"><HiArrowPath className="w-4 h-4" /></button>
                      )}
                      {canSend && ["QUEUED", "SCHEDULED", "RETRYING"].includes(m.status) && (
                        <button onClick={() => onCancel(m)} title="Cancel"
                          className="p-1.5 text-red-400 hover:text-red-600 hover:bg-red-50 rounded-lg"><HiNoSymbol className="w-4 h-4" /></button>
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

function AnalyticsPanel({ analytics }) {
  if (!analytics) return null;
  const dailyMax = Math.max(1, ...(analytics.daily || []).map((d) => d.total));
  const statusEntries = Object.entries(analytics.byStatus || {});
  const statusMax = Math.max(1, ...statusEntries.map(([, v]) => v));

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-4">
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5">
          <h3 className="font-semibold text-gray-800 text-sm mb-3 flex items-center gap-2">
            <HiChartBar className="w-4 h-4 text-amber-600" /> Delivery performance
          </h3>
          <div className="space-y-2.5">
            {statusEntries.map(([name, value]) => (
              <div key={name}>
                <div className="flex items-center justify-between text-[11px] mb-1">
                  <span className="text-gray-600 font-medium">{name}</span>
                  <span className="text-gray-400">{value}</span>
                </div>
                <div className="h-2 rounded-full bg-gray-100 overflow-hidden">
                  <div className={`h-full rounded-full ${
                    name === "DELIVERED" ? "bg-emerald-500" : name === "FAILED" ? "bg-red-500"
                      : name === "RETRYING" || name === "QUEUED" ? "bg-amber-500" : "bg-sky-500"
                  }`} style={{ width: `${Math.max(2, (value / statusMax) * 100)}%` }} />
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5">
          <h3 className="font-semibold text-gray-800 text-sm mb-3 flex items-center gap-2">
            <HiCalendarDays className="w-4 h-4 text-amber-600" /> Last 7 days
          </h3>
          <div className="flex items-end justify-between gap-2 h-36">
            {(analytics.daily || []).map((d) => (
              <div key={d.date} className="flex-1 flex flex-col items-center gap-1">
                <div className="w-full flex flex-col justify-end gap-0.5" style={{ height: "100px" }}>
                  <div className="w-full bg-emerald-400 rounded-t" style={{ height: `${(d.delivered / dailyMax) * 100}%` }} title={`${d.delivered} delivered`} />
                  <div className="w-full bg-red-400 rounded-b" style={{ height: `${(d.failed / dailyMax) * 100}%` }} title={`${d.failed} failed`} />
                </div>
                <span className="text-[9px] text-gray-400">{new Date(d.date).toLocaleDateString(undefined, { day: "2-digit" })}</span>
                <span className="text-[9px] font-semibold text-gray-600">{d.total}</span>
              </div>
            ))}
          </div>
          <div className="flex gap-3 mt-2 text-[10px] text-gray-400">
            <span className="flex items-center gap-1"><span className="w-2 h-2 rounded bg-emerald-400" /> delivered</span>
            <span className="flex items-center gap-1"><span className="w-2 h-2 rounded bg-red-400" /> failed</span>
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5">
          <h3 className="font-semibold text-gray-800 text-sm mb-3 flex items-center gap-2">
            <HiCurrencyDollar className="w-4 h-4 text-amber-600" /> Cost and delivery rate
          </h3>
          <p className="text-3xl font-bold text-gray-800">{analytics.deliveryRate}%</p>
          <p className="text-[11px] text-gray-400">delivered of {analytics.total} messages</p>
          <div className="mt-4 rounded-xl bg-gradient-to-br from-[#3d1209] to-[#7a2a15] p-4 text-white">
            <p className="text-[10px] uppercase tracking-wide text-amber-300/70">Estimated spend</p>
            <p className="text-xl font-bold mt-0.5">ETB {Number(analytics.estimatedCost || 0).toFixed(2)}</p>
            <p className="text-[10px] text-amber-200/60 mt-1">Based on segments × provider rate</p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5">
          <h3 className="font-semibold text-gray-800 text-sm mb-3">Failure reasons</h3>
          {Object.keys(analytics.failureReasons || {}).length === 0 ? (
            <p className="text-xs text-gray-400">No failed, retrying or blocked messages.</p>
          ) : (
            <div className="space-y-2">
              {Object.entries(analytics.failureReasons).map(([reason, count]) => (
                <div key={reason} className="flex items-center justify-between rounded-lg bg-gray-50 px-3 py-2">
                  <span className="text-xs font-mono text-gray-600">{reason}</span>
                  <Badge tone="red">{count}</Badge>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5">
          <h3 className="font-semibold text-gray-800 text-sm mb-3">Providers</h3>
          <div className="space-y-2">
            {(analytics.providers || []).map((p) => (
              <div key={p.provider} className="flex items-center justify-between rounded-lg border border-gray-100 px-3 py-2">
                <div>
                  <p className="text-xs font-semibold text-gray-700">{p.provider}</p>
                  <p className="text-[10px] text-gray-400">{p.total} total · {p.failed} failed</p>
                </div>
                <Badge tone={p.deliveryRate >= 70 ? "green" : p.deliveryRate >= 40 ? "amber" : "red"}>{p.deliveryRate}%</Badge>
              </div>
            ))}
          </div>
          <div className="mt-4 flex flex-wrap gap-1.5">
            {Object.entries(analytics.byCategory || {}).map(([cat, count]) => (
              <Badge key={cat} tone={CATEGORY_TONE[cat] || "gray"}>{cat}: {count}</Badge>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

function OptOutList({ optOuts, canSend, onRestore }) {
  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
      <div className="px-5 py-4 border-b border-gray-100">
        <h3 className="font-semibold text-gray-800">SMS opt-outs</h3>
        <p className="text-[11px] text-gray-400 mt-0.5">
          Customers who reply STOP are blocked from alert, transaction and marketing SMS. OTP and service replies still work.
        </p>
      </div>
      {optOuts.length === 0 ? (
        <EmptyState icon={HiNoSymbol} title="No opt-outs" subtitle="Customers can reply STOP to unsubscribe." />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
              <tr>
                <th className="px-5 py-3 font-semibold">Phone</th>
                <th className="px-5 py-3 font-semibold">Status</th>
                <th className="px-5 py-3 font-semibold">Reason</th>
                <th className="px-5 py-3 font-semibold">Source</th>
                <th className="px-5 py-3 font-semibold">Updated</th>
                <th className="px-5 py-3 font-semibold text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {optOuts.map((o) => (
                <tr key={o.id} className="hover:bg-gray-50/60">
                  <td className="px-5 py-3 font-mono text-xs text-gray-700">{o.phone}</td>
                  <td className="px-5 py-3"><Badge tone={o.active ? "red" : "green"}>{o.active ? "OPTED OUT" : "ACTIVE"}</Badge></td>
                  <td className="px-5 py-3 text-xs text-gray-500">{o.reason || "—"}</td>
                  <td className="px-5 py-3 text-xs text-gray-500">{o.source || "—"}</td>
                  <td className="px-5 py-3 text-xs text-gray-500">{fmt(o.updatedAt || o.createdAt)}</td>
                  <td className="px-5 py-3 text-right">
                    {canSend && o.active && (
                      <button onClick={() => onRestore(o)}
                        className="inline-flex items-center gap-1 text-[11px] font-semibold text-green-600 hover:bg-green-50 px-2.5 py-1.5 rounded-lg">
                        <HiArrowUturnLeft className="w-3.5 h-3.5" /> Re-enable
                      </button>
                    )}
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

function MessageDetail({ detail, loading, canSend, onClose, onRetry, onCancel }) {
  const message = detail?.message;
  return (
    <Modal icon={HiChatBubbleLeftRight} title={message ? `SMS #${message.id}` : "SMS timeline"}
      subtitle={message ? `${message.toPhone} · ${message.status}` : "Loading"} onClose={onClose} wide>
      {loading || !message ? (
        <div className="flex items-center justify-center gap-2 py-10 text-gray-400 text-sm">
          <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" /> Loading timeline...
        </div>
      ) : (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-1.5">
            <Badge tone={STATUS_TONE[message.status] || "gray"}>{message.status}</Badge>
            <Badge tone={CATEGORY_TONE[message.category] || "gray"}>{message.category}</Badge>
            <Badge tone="violet">{message.priority}</Badge>
            {message.templateCode && <Badge tone="sky">{message.templateCode}</Badge>}
            {message.batchId && <Badge tone="gray">{message.batchId}</Badge>}
          </div>

          <div className="rounded-xl bg-gray-50 border border-gray-100 px-4 py-3">
            <p className="text-sm text-gray-700 whitespace-pre-wrap">{message.body}</p>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 text-xs">
            <Info label="Customer" value={message.customerNo || "—"} mono />
            <Info label="Provider" value={message.provider || "—"} />
            <Info label="Provider message ID" value={message.providerMessageId || "—"} mono />
            <Info label="Provider status" value={message.providerStatus || "—"} />
            <Info label="Segments" value={message.segments} />
            <Info label="Cost" value={money(message.cost)} />
            <Info label="Language" value={message.language} />
            <Info label="Attempts" value={`${message.attempts}/${message.maxAttempts}`} />
            <Info label="Created" value={fmt(message.createdAt)} />
            <Info label="Scheduled" value={fmt(message.scheduledAt)} />
            <Info label="Last attempt" value={fmt(message.lastAttemptAt)} />
            <Info label="Next attempt" value={fmt(message.nextAttemptAt)} />
            <Info label="Delivered" value={fmt(message.deliveredAt)} />
            <Info label="Failure code" value={message.failureCode || "—"} mono />
            <Info label="Error" value={message.error || "—"} />
            <Info label="Requested by" value={message.requestedBy || "—"} />
          </div>

          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wide text-gray-500 mb-2">Lifecycle timeline</h4>
            <div className="space-y-0">
              {(detail.events || []).map((e, i) => (
                <div key={e.id || i} className="flex gap-3">
                  <div className="flex flex-col items-center">
                    <span className="w-2.5 h-2.5 rounded-full bg-[#3d1209] mt-1.5" />
                    {i < detail.events.length - 1 && <span className="w-px flex-1 bg-gray-200" />}
                  </div>
                  <div className="pb-3 min-w-0">
                    <div className="flex items-center gap-2 flex-wrap">
                      <Badge tone={EVENT_TONE[e.eventType] || "gray"}>{e.eventType.replaceAll("_", " ")}</Badge>
                      <span className="text-[10px] text-gray-400">{fmt(e.occurredAt)}</span>
                    </div>
                    {e.detail && <p className="text-xs text-gray-600 mt-1">{e.detail}</p>}
                    <p className="text-[10px] text-gray-400 mt-0.5">by {e.actor || "system"}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>

          {canSend && !["DELIVERED", "CANCELLED", "BLOCKED"].includes(message.status) && (
            <div className="flex gap-2">
              <button onClick={() => { onRetry(message); onClose(); }}
                className="flex items-center gap-1.5 text-xs font-semibold text-amber-700 border border-amber-200 bg-amber-50 px-3 py-2 rounded-xl">
                <HiArrowPath className="w-3.5 h-3.5" /> Retry message
              </button>
              {["QUEUED", "SCHEDULED", "RETRYING"].includes(message.status) && (
                <button onClick={() => { onCancel(message); onClose(); }}
                  className="flex items-center gap-1.5 text-xs font-semibold text-red-600 border border-red-200 bg-red-50 px-3 py-2 rounded-xl">
                  <HiNoSymbol className="w-3.5 h-3.5" /> Cancel
                </button>
              )}
            </div>
          )}
        </div>
      )}
    </Modal>
  );
}

function Info({ label, value, mono }) {
  return (
    <div>
      <p className="text-[10px] uppercase tracking-wide text-gray-400 font-semibold">{label}</p>
      <p className={`text-gray-700 mt-0.5 break-words ${mono ? "font-mono text-[11px]" : ""}`}>{value}</p>
    </div>
  );
}

function TemplateList({ templates }) {
  if (templates.length === 0) {
    return (
      <div className="bg-white rounded-2xl border border-gray-100 shadow-sm">
        <EmptyState icon={HiDocumentText} title="No templates yet" subtitle="Create a reusable message template." />
      </div>
    );
  }
  return (
    <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
      {templates.map((tpl) => (
        <div key={tpl.id} className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
          <div className="flex items-center justify-between gap-3 px-5 py-3.5 border-b border-gray-100">
            <div>
              <p className="font-semibold text-gray-800 text-sm">{tpl.name}</p>
              <p className="text-[11px] font-mono text-gray-400">{tpl.code}</p>
            </div>
            <Badge tone={CATEGORY_TONE[tpl.category] || "gray"}>{tpl.category}</Badge>
          </div>
          <div className="p-5 space-y-3">
            <div>
              <p className="text-[10px] font-semibold uppercase tracking-wide text-gray-400 mb-1">English</p>
              <p className="text-xs text-gray-600 leading-relaxed">{tpl.bodyEn}</p>
            </div>
            {tpl.bodyAm && (
              <div>
                <p className="text-[10px] font-semibold uppercase tracking-wide text-gray-400 mb-1">Amharic</p>
                <p className="text-xs text-gray-600 leading-relaxed">{tpl.bodyAm}</p>
              </div>
            )}
          </div>
        </div>
      ))}
    </div>
  );
}

function SendForm({ templates, onSent, onError }) {
  const [mode, setMode] = useState("single");
  const [form, setForm] = useState({
    toPhone: "",
    phones: "",
    templateCode: "",
    message: "",
    category: "ALERT",
    priority: "NORMAL",
    language: "EN",
    scheduledAt: "",
  });
  const [busy, setBusy] = useState(false);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const chooseTemplate = (e) => {
    const code = e.target.value;
    const tpl = templates.find((t) => t.code === code);
    setForm((f) => ({
      ...f,
      templateCode: code,
      message: tpl ? tpl.bodyEn : f.message,
      category: tpl ? tpl.category : f.category,
    }));
  };

  const submit = async (e) => {
    e.preventDefault();
    onError("");
    if (mode === "single" && !form.toPhone.trim()) {
      onError("Recipient phone number is required.");
      return;
    }
    if (mode === "bulk" && !form.phones.trim()) {
      onError("Add at least one recipient phone number.");
      return;
    }
    if (!form.message.trim() && !form.templateCode) {
      onError("Choose a template or type a message.");
      return;
    }
    setBusy(true);
    try {
      const scheduledAt = form.scheduledAt ? new Date(form.scheduledAt).toISOString() : null;
      if (mode === "single") {
        const { data } = await api.post("/sms/send", {
          toPhone: form.toPhone.trim(),
          templateCode: form.templateCode || null,
          message: form.message.trim() || null,
          category: form.category,
          priority: form.priority,
          language: form.language,
          scheduledAt,
        });
        setForm({ toPhone: "", phones: "", templateCode: "", message: "", category: "ALERT", priority: "NORMAL", language: "EN", scheduledAt: "" });
        onSent(`SMS ${data.id} ${data.status === "SCHEDULED" ? "scheduled" : "queued"} for ${data.toPhone}.`);
      } else {
        const toPhones = form.phones.split(/[\n,;]+/).map((p) => p.trim()).filter(Boolean);
        const { data } = await api.post("/sms/bulk", {
          toPhones,
          templateCode: form.templateCode || null,
          message: form.message.trim() || null,
          category: form.category,
          priority: form.priority,
          language: form.language,
          scheduledAt,
        });
        setForm({ toPhone: "", phones: "", templateCode: "", message: "", category: "ALERT", priority: "NORMAL", language: "EN", scheduledAt: "" });
        onSent(`Batch ${data.batchId}: ${data.queued} queued, ${data.scheduled} scheduled, ${data.skipped} skipped, ${data.invalid} invalid.`);
      }
    } catch (err) {
      onError(err.response?.data?.message || "Could not send the SMS.");
    } finally {
      setBusy(false);
    }
  };

  const segments = Math.max(1, Math.ceil((form.message || "").length / 160));
  const bulkCount = form.phones.split(/[\n,;]+/).map((p) => p.trim()).filter(Boolean).length;

  return (
    <div className="grid grid-cols-1 xl:grid-cols-3 gap-5">
      <form onSubmit={submit} className="xl:col-span-2 bg-white rounded-2xl border border-gray-100 shadow-sm p-5 space-y-4">
        <div className="flex gap-1.5">
          {[
            { key: "single", label: "Single recipient" },
            { key: "bulk", label: "Bulk batch" },
          ].map((m) => (
            <button key={m.key} type="button" onClick={() => setMode(m.key)}
              className={`text-xs font-semibold px-3.5 py-2 rounded-full border transition-colors ${
                mode === m.key ? "bg-[#3d1209] text-white border-[#3d1209]" : "bg-white text-gray-500 border-gray-200"
              }`}>{m.label}</button>
          ))}
        </div>

        {mode === "single" ? (
          <Field label="Recipient phone">
            <input className={inputClass} value={form.toPhone} onChange={set("toPhone")} placeholder="e.g. 0911234567" />
          </Field>
        ) : (
          <Field label="Recipient phones" hint={`${bulkCount} unique recipient(s). Separate with new lines, commas or semicolons.`}>
            <textarea className={inputClass} rows={4} value={form.phones} onChange={set("phones")}
              placeholder={"0911234567\n0922345678\n0933456789"} />
          </Field>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <Field label="Category">
            <select className={inputClass} value={form.category} onChange={set("category")}>
              {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Field>
          <Field label="Priority">
            <select className={inputClass} value={form.priority} onChange={set("priority")}>
              {PRIORITIES.map((p) => <option key={p} value={p}>{p}</option>)}
            </select>
          </Field>
          <Field label="Language">
            <select className={inputClass} value={form.language} onChange={set("language")}>
              <option value="EN">English</option>
              <option value="AM">Amharic</option>
            </select>
          </Field>
        </div>

        <Field label="Template (optional)" hint="Picking a template fills the message with its body.">
          <select className={inputClass} value={form.templateCode} onChange={chooseTemplate}>
            <option value="">— No template —</option>
            {templates.map((t) => <option key={t.id} value={t.code}>{t.code} · {t.name}</option>)}
          </select>
        </Field>

        <Field label="Message" hint={`${(form.message || "").length} characters · ${segments} SMS segment${segments > 1 ? "s" : ""}`}>
          <textarea className={inputClass} rows={5} value={form.message} onChange={set("message")} placeholder="Dear customer, ..." />
        </Field>

        <Field label="Schedule for later (optional)" hint="Leave blank to send immediately. Scheduled messages are dispatched by the SMS scheduler.">
          <input type="datetime-local" className={inputClass} value={form.scheduledAt} onChange={set("scheduledAt")} />
        </Field>

        <div className="flex items-center justify-between gap-3 pt-1">
          <p className="text-[11px] text-gray-400 flex items-center gap-1">
            <HiBolt className="w-3.5 h-3.5 text-amber-500" />
            {form.scheduledAt ? "Will be queued as SCHEDULED." : "Will be dispatched immediately and tracked in the log."}
          </p>
          <button type="submit" disabled={busy}
            className="flex items-center gap-2 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold px-5 py-2.5 rounded-xl text-sm disabled:opacity-60">
            {busy ? <><Spinner /> Sending...</> : <><HiPaperAirplane className="w-4 h-4" /> {mode === "bulk" ? "Send batch" : "Send SMS"}</>}
          </button>
        </div>
      </form>

      <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5 h-fit">
        <h3 className="font-semibold text-gray-800 text-sm mb-3 flex items-center gap-2">
          <HiClock className="w-4 h-4 text-amber-600" /> Preview
        </h3>
        <div className="rounded-2xl bg-gradient-to-br from-[#3d1209] to-[#5a1b0e] p-4 text-white">
          <div className="flex items-center justify-between text-[10px] text-amber-300/70 mb-2">
            <span>Bunna Bank</span>
            <span>{form.category} · {form.priority}</span>
          </div>
          <p className="text-xs leading-relaxed min-h-[64px] whitespace-pre-wrap">
            {form.message || "Your message preview will appear here."}
          </p>
          <div className="mt-3 text-[10px] text-amber-200/60 font-mono">
            {mode === "bulk" ? `${bulkCount} recipients` : (form.toPhone || "recipient")}
          </div>
          {form.scheduledAt && (
            <div className="mt-1 text-[10px] text-amber-200/60">Scheduled {fmt(form.scheduledAt)}</div>
          )}
        </div>
        <div className="mt-4 space-y-2 text-[11px] text-gray-500">
          <p className="flex items-center gap-2"><HiUsers className="w-3.5 h-3.5 text-gray-400" /> Opted-out recipients are blocked automatically.</p>
          <p className="flex items-center gap-2"><HiArrowPath className="w-3.5 h-3.5 text-gray-400" /> Failed deliveries retry up to {3} times.</p>
          <p className="flex items-center gap-2"><HiCalendarDays className="w-3.5 h-3.5 text-gray-400" /> Every state change is stored in the timeline.</p>
        </div>
      </div>
    </div>
  );
}

function CreateTemplateModal({ onClose, onCreated }) {
  const [form, setForm] = useState({
    code: "",
    name: "",
    category: "ALERT",
    bodyEn: "",
    bodyAm: "",
  });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    if (!form.code.trim() || !form.name.trim() || !form.bodyEn.trim()) {
      setError("Code, name and English body are required.");
      return;
    }
    setBusy(true);
    try {
      const { data } = await api.post("/sms/templates", {
        code: form.code.trim(),
        name: form.name.trim(),
        category: form.category,
        bodyEn: form.bodyEn.trim(),
        bodyAm: form.bodyAm.trim() || null,
      });
      onCreated(data.code);
    } catch (err) {
      setError(err.response?.data?.message || "Could not create the template.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal icon={HiDocumentText} title="New SMS template" subtitle="Reusable message for staff" onClose={onClose} wide>
      <form onSubmit={submit} className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Field label="Code">
            <input className={inputClass} value={form.code} onChange={set("code")} placeholder="e.g. LOAN_DUE" />
          </Field>
          <Field label="Category">
            <select className={inputClass} value={form.category} onChange={set("category")}>
              {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Field>
        </div>
        <Field label="Name">
          <input className={inputClass} value={form.name} onChange={set("name")} placeholder="e.g. Loan repayment reminder" />
        </Field>
        <Field label="English body" hint="Use {name}, {amount}, {account}, {balance} and other placeholders.">
          <textarea className={inputClass} rows={3} value={form.bodyEn} onChange={set("bodyEn")} placeholder="Dear {name}, ..." />
        </Field>
        <Field label="Amharic body (optional)">
          <textarea className={inputClass} rows={3} value={form.bodyAm} onChange={set("bodyAm")} placeholder="ውድ {name}፣ ..." />
        </Field>
        {error && <p className="text-xs text-red-600 bg-red-50 rounded-lg px-3 py-2">{error}</p>}
        <div className="flex gap-3 pt-1">
          <button type="button" onClick={onClose} className="flex-1 border border-gray-200 text-gray-600 font-medium py-2.5 rounded-xl text-sm hover:bg-gray-50">
            Cancel
          </button>
          <button type="submit" disabled={busy} className="flex-1 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold py-2.5 rounded-xl text-sm flex items-center justify-center gap-2 disabled:opacity-60">
            {busy ? <><Spinner /> Saving...</> : "Create template"}
          </button>
        </div>
      </form>
    </Modal>
  );
}
