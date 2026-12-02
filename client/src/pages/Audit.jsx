import { useCallback, useEffect, useMemo, useState } from "react";
import {
  HiClipboardDocumentList, HiMagnifyingGlass, HiShieldCheck,
} from "react-icons/hi2";
import api from "../api/axios";
import {
  Badge, PageHeader, RefreshButton, ErrorBanner, EmptyState,
} from "../components/AdminBits";

function actionTone(action = "") {
  if (action.startsWith("DEMO_LOGIN") || action === "LOGIN") return "blue";
  if (action.startsWith("UNLOCK_APPROVE") || action.startsWith("UNLOCK_VERIFY")) return "green";
  if (action.startsWith("UNLOCK")) return "amber";
  if (action.startsWith("SMS")) return "violet";
  if (action.startsWith("USER")) return "slate";
  if (action.startsWith("CHANGE_PASSWORD")) return "red";
  if (action.startsWith("BRANCH")) return "sky";
  return "gray";
}

function fmt(value) {
  if (!value) return "—";
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? value : d.toLocaleString();
}

export default function Audit() {
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const { data } = await api.get("/audit/logs");
      setLogs(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load the audit trail.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return logs;
    return logs.filter((l) =>
      [l.actorUsername, l.action, l.entityType, l.entityId, l.detail, l.ipAddress]
        .filter(Boolean)
        .some((v) => String(v).toLowerCase().includes(q))
    );
  }, [logs, query]);

  return (
    <div>
      <PageHeader
        icon={HiClipboardDocumentList}
        title="Audit Trail"
        subtitle="Every sensitive action is recorded with actor, entity, and timestamp."
      >
        <RefreshButton onClick={load} loading={loading} />
      </PageHeader>

      <ErrorBanner message={error} onClose={() => setError("")} />

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 mb-6">
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-4">
          <div className="text-[11px] uppercase tracking-wide text-gray-400 font-semibold">Events shown</div>
          <div className="text-xl font-bold text-gray-800">{filtered.length}</div>
        </div>
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-4">
          <div className="text-[11px] uppercase tracking-wide text-gray-400 font-semibold">Total events</div>
          <div className="text-xl font-bold text-gray-800">{logs.length}</div>
        </div>
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-4">
          <div className="text-[11px] uppercase tracking-wide text-gray-400 font-semibold">Distinct actors</div>
          <div className="text-xl font-bold text-gray-800">{new Set(logs.map((l) => l.actorUsername)).size}</div>
        </div>
      </div>

      <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 px-5 py-4 border-b border-gray-100">
          <h3 className="font-semibold text-gray-800 flex items-center gap-2">
            <HiShieldCheck className="w-4 h-4 text-amber-600" /> Security events
          </h3>
          <div className="flex items-center gap-2 border border-gray-200 rounded-xl px-3 py-1.5">
            <HiMagnifyingGlass className="w-4 h-4 text-gray-400" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search actor, action, entity..."
              className="text-sm outline-none bg-transparent w-56"
            />
          </div>
        </div>

        {loading ? (
          <div className="flex items-center justify-center gap-3 py-16 text-gray-400 text-sm">
            <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
            Loading audit trail...
          </div>
        ) : filtered.length === 0 ? (
          <EmptyState icon={HiClipboardDocumentList} title="No audit events found" subtitle="Try a different search." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50/70 text-left text-[11px] uppercase tracking-wide text-gray-400">
                <tr>
                  <th className="px-5 py-3 font-semibold">When</th>
                  <th className="px-5 py-3 font-semibold">Actor</th>
                  <th className="px-5 py-3 font-semibold">Action</th>
                  <th className="px-5 py-3 font-semibold">Entity</th>
                  <th className="px-5 py-3 font-semibold">Detail</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {filtered.map((l) => (
                  <tr key={l.id} className="hover:bg-gray-50/60">
                    <td className="px-5 py-3 text-xs text-gray-500 whitespace-nowrap">{fmt(l.createdAt)}</td>
                    <td className="px-5 py-3">
                      <span className="font-medium text-gray-800">{l.actorUsername || "system"}</span>
                      <div className="text-[11px] text-gray-400 font-mono">{l.ipAddress || "—"}</div>
                    </td>
                    <td className="px-5 py-3"><Badge tone={actionTone(l.action)}>{l.action}</Badge></td>
                    <td className="px-5 py-3 text-xs text-gray-600 whitespace-nowrap">
                      {l.entityType || "—"}
                      {l.entityId && l.entityId !== "0" && <span className="text-gray-400 font-mono"> #{l.entityId}</span>}
                    </td>
                    <td className="px-5 py-3 text-xs text-gray-600 max-w-md">{l.detail || "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
