import { useCallback, useEffect, useMemo, useState } from "react";
import {
  HiChatBubbleLeftRight, HiPaperAirplane, HiDocumentText,
  HiCheckCircle, HiXCircle, HiClock, HiCurrencyDollar,
  HiPlus, HiMagnifyingGlass,
} from "react-icons/hi2";
import api from "../api/axios";
import {
  Badge, PageHeader, StatCard, RefreshButton, Spinner,
  ErrorBanner, SuccessBanner, EmptyState, Field, inputClass, Modal,
} from "../components/AdminBits";

const CATEGORIES = ["ALERT", "TRANSACTION", "OTP", "SERVICE", "MARKETING"];

const STATUS_TONE = {
  QUEUED: "amber",
  SENT: "blue",
  DELIVERED: "green",
  FAILED: "red",
};

const CATEGORY_TONE = {
  ALERT: "amber",
  TRANSACTION: "blue",
  OTP: "violet",
  SERVICE: "sky",
  MARKETING: "green",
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

export default function Sms() {
  const user = readUser();
  const canSend = can(user, "sms:send");

  const [tab, setTab] = useState("messages");
  const [messages, setMessages] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [showTemplateModal, setShowTemplateModal] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [msgRes, tplRes, statRes] = await Promise.all([
        api.get("/sms/messages"),
        api.get("/sms/templates"),
        api.get("/sms/stats"),
      ]);
      setMessages(msgRes.data || []);
      setTemplates(tplRes.data || []);
      setStats(statRes.data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load SMS data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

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
        subtitle="Send customer alerts, review the delivery log, and manage message templates."
      >
        <RefreshButton onClick={load} loading={loading} />
        {canSend && (
          <button
            onClick={() => setShowTemplateModal(true)}
            className="flex items-center gap-2 bg-white border border-gray-200 hover:border-amber-300 text-gray-600 hover:text-[#3d1209] text-sm font-medium px-3.5 py-2 rounded-xl transition-colors"
          >
            <HiPlus className="w-4 h-4" /> Template
          </button>
        )}
      </PageHeader>

      <ErrorBanner message={error} onClose={() => setError("")} />
      <SuccessBanner message={notice} />

      <div className="grid grid-cols-2 lg:grid-cols-5 gap-3 mb-6">
        <StatCard icon={HiChatBubbleLeftRight} label="Messages" value={stats?.total ?? "—"} tone="blue" />
        <StatCard icon={HiPaperAirplane} label="Sent" value={stats?.sent ?? "—"} tone="amber" />
        <StatCard icon={HiCheckCircle} label="Delivered" value={stats?.delivered ?? "—"} tone="green" />
        <StatCard icon={HiXCircle} label="Failed" value={stats?.failed ?? "—"} tone="red" />
        <StatCard icon={HiCurrencyDollar} label="Est. cost (ETB)" value={stats?.estimatedCost != null ? Number(stats.estimatedCost).toFixed(2) : "—"} tone="violet" />
      </div>

      <div className="flex gap-1.5 mb-4">
        {[
          { key: "messages", label: "Message log", icon: HiChatBubbleLeftRight },
          { key: "templates", label: "Templates", icon: HiDocumentText },
          ...(canSend ? [{ key: "send", label: "Send SMS", icon: HiPaperAirplane }] : []),
        ].map(({ key, label, icon: Icon }) => (
          <button
            key={key}
            onClick={() => setTab(key)}
            className={`flex items-center gap-1.5 text-xs font-semibold px-3.5 py-2 rounded-full border transition-colors ${
              tab === key
                ? "bg-[#3d1209] text-white border-[#3d1209]"
                : "bg-white text-gray-500 border-gray-200 hover:border-amber-300 hover:text-[#3d1209]"
            }`}
          >
            <Icon className="w-3.5 h-3.5" /> {label}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm flex items-center justify-center gap-3 py-16 text-gray-400 text-sm">
          <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
          Loading SMS data...
        </div>
      ) : tab === "messages" ? (
        <MessageLog messages={messages} />
      ) : tab === "templates" ? (
        <TemplateList templates={templates} />
      ) : (
        <SendForm templates={templates} onSent={onSent} onError={setError} />
      )}

      {showTemplateModal && (
        <CreateTemplateModal
          onClose={() => setShowTemplateModal(false)}
          onCreated={(code) => {
            setShowTemplateModal(false);
            setNotice(`Template ${code} created.`);
            load();
          }}
        />
      )}
    </div>
  );
}

function MessageLog({ messages }) {
  const [query, setQuery] = useState("");
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return messages;
    return messages.filter((m) =>
      [m.toPhone, m.body, m.category, m.status, m.requestedBy]
        .filter(Boolean)
        .some((v) => String(v).toLowerCase().includes(q))
    );
  }, [messages, query]);

  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
      <div className="flex flex-wrap items-center justify-between gap-3 px-5 py-4 border-b border-gray-100">
        <h3 className="font-semibold text-gray-800">Outbound messages</h3>
        <div className="flex items-center gap-2 border border-gray-200 rounded-xl px-3 py-1.5">
          <HiMagnifyingGlass className="w-4 h-4 text-gray-400" />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search phone, body, status..."
            className="text-sm outline-none bg-transparent w-52"
          />
        </div>
      </div>
      {filtered.length === 0 ? (
        <EmptyState icon={HiChatBubbleLeftRight} title="No messages found" subtitle="Send an SMS to see it in this log." />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
              <tr>
                <th className="px-5 py-3 font-semibold">Recipient</th>
                <th className="px-5 py-3 font-semibold">Message</th>
                <th className="px-5 py-3 font-semibold">Category</th>
                <th className="px-5 py-3 font-semibold">Status</th>
                <th className="px-5 py-3 font-semibold text-right">Cost</th>
                <th className="px-5 py-3 font-semibold">Sent</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {filtered.map((m) => (
                <tr key={m.id} className="hover:bg-gray-50/60">
                  <td className="px-5 py-3 font-mono text-xs text-gray-700 whitespace-nowrap">{m.toPhone}</td>
                  <td className="px-5 py-3 text-gray-600 max-w-sm">
                    <p className="line-clamp-2" title={m.body}>{m.body}</p>
                    <p className="text-[11px] text-gray-400 mt-0.5">by {m.requestedBy || "—"} · {m.segments} seg</p>
                  </td>
                  <td className="px-5 py-3"><Badge tone={CATEGORY_TONE[m.category] || "gray"}>{m.category}</Badge></td>
                  <td className="px-5 py-3"><Badge tone={STATUS_TONE[m.status] || "gray"}>{m.status}</Badge></td>
                  <td className="px-5 py-3 text-right font-mono text-xs text-gray-600">{m.cost != null ? Number(m.cost).toFixed(2) : "—"}</td>
                  <td className="px-5 py-3 text-xs text-gray-500 whitespace-nowrap">{fmt(m.sentAt || m.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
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
                <p className="text-[10px] font-semibold uppercase tracking-wide text-gray-400 mb-1">አማርኛ</p>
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
  const [form, setForm] = useState({
    toPhone: "",
    templateCode: "",
    message: "",
    category: "ALERT",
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
    if (!form.toPhone.trim()) {
      onError("Recipient phone number is required.");
      return;
    }
    if (!form.message.trim() && !form.templateCode) {
      onError("Choose a template or type a message.");
      return;
    }
    setBusy(true);
    try {
      const { data } = await api.post("/sms/send", {
        toPhone: form.toPhone.trim(),
        templateCode: form.templateCode || null,
        message: form.message.trim() || null,
        category: form.category,
      });
      setForm({ toPhone: "", templateCode: "", message: "", category: "ALERT" });
      onSent(`SMS ${data.id} sent to ${data.toPhone} (${data.status}).`);
    } catch (err) {
      onError(err.response?.data?.message || "Could not send the SMS.");
    } finally {
      setBusy(false);
    }
  };

  const segments = Math.max(1, Math.ceil((form.message || "").length / 160));

  return (
    <div className="grid grid-cols-1 xl:grid-cols-3 gap-5">
      <form onSubmit={submit} className="xl:col-span-2 bg-white rounded-2xl border border-gray-100 shadow-sm p-5 space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Field label="Recipient phone">
            <input className={inputClass} value={form.toPhone} onChange={set("toPhone")} placeholder="e.g. 0911234567" />
          </Field>
          <Field label="Category">
            <select className={inputClass} value={form.category} onChange={set("category")}>
              {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Field>
        </div>

        <Field label="Template (optional)" hint="Picking a template fills the message with its English body.">
          <select className={inputClass} value={form.templateCode} onChange={chooseTemplate}>
            <option value="">— No template —</option>
            {templates.map((t) => <option key={t.id} value={t.code}>{t.code} · {t.name}</option>)}
          </select>
        </Field>

        <Field label="Message" hint={`${(form.message || "").length} characters · ${segments} SMS segment${segments > 1 ? "s" : ""}`}>
          <textarea className={inputClass} rows={5} value={form.message} onChange={set("message")} placeholder="Dear customer, ..." />
        </Field>

        <div className="flex items-center justify-between gap-3 pt-1">
          <p className="text-[11px] text-gray-400">Messages are recorded instantly in the delivery log.</p>
          <button type="submit" disabled={busy} className="flex items-center gap-2 bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold px-5 py-2.5 rounded-xl text-sm disabled:opacity-60">
            {busy ? <><Spinner /> Sending...</> : <><HiPaperAirplane className="w-4 h-4" /> Send SMS</>}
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
            <span>{form.category}</span>
          </div>
          <p className="text-xs leading-relaxed min-h-[64px] whitespace-pre-wrap">
            {form.message || "Your message preview will appear here."}
          </p>
          <div className="mt-3 text-[10px] text-amber-200/60 font-mono">{form.toPhone || "recipient"}</div>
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
        <Field label="English body">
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
