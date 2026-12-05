import { useCallback, useEffect, useMemo, useState } from "react";
import { useLang } from "../i18n/LanguageContext";
import api from "../api/axios";
import { HiBuildingOffice2, HiChartBar, HiUsers, HiArrowPath } from "react-icons/hi2";

// ── helpers ──────────────────────────────────────────────────────────────────
function metrics(source) {
  return {
    total: source.total ?? 0,
    active: source.active ?? 0,
    inactive: (source.total ?? 0) - (source.active ?? 0),
    lien: source.lien ?? 0,
    frozen: source.frozen ?? 0,
    dormant: source.dormant ?? 0,
    closed: source.closed ?? 0,
    balance: Number(source.totalBalance ?? 0),
  };
}

const money = (value) =>
  new Intl.NumberFormat("en-ET", { maximumFractionDigits: 0 }).format(value || 0);

// ── sub-components ────────────────────────────────────────────────────────────
function MetricGrid({ m, compact, t }) {
  const items = [
    { label: t.metricTotal,    value: m.total,    bg: "bg-gray-50",    text: "text-gray-800"  },
    { label: t.metricActive,   value: m.active,   bg: "bg-green-50",   text: "text-green-700" },
    { label: t.metricInactive, value: m.inactive, bg: "bg-gray-50",    text: "text-gray-600"  },
    { label: t.metricLien,     value: m.lien,     bg: "bg-orange-50",  text: "text-orange-700"},
    { label: t.metricFrozen,   value: m.frozen,   bg: "bg-red-50",     text: "text-red-700"   },
    { label: t.metricDormant,  value: m.dormant,  bg: "bg-yellow-50",  text: "text-yellow-700"},
  ];
  return (
    <div className={`grid gap-2 ${compact ? "grid-cols-3 xl:grid-cols-6" : "grid-cols-2 xl:grid-cols-6"}`}>
      {items.map(it => (
        <div key={it.label} className={`${it.bg} rounded-xl px-3 py-3 text-center`}>
          <div className={`text-xl font-bold font-mono ${it.text}`}>{it.value}</div>
          <div className="text-xs text-gray-500 mt-0.5">{it.label}</div>
        </div>
      ))}
    </div>
  );
}

function Loading({ label }) {
  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm flex items-center justify-center gap-3 py-20 text-gray-400 text-sm">
      <span className="w-4 h-4 border-2 border-gray-200 border-t-[#3d1209] rounded-full animate-spin" />
      {label}
    </div>
  );
}

// ── main component ────────────────────────────────────────────────────────────
export default function Reports() {
  const { t } = useLang();
  const [currentUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("user") || "null");
    } catch {
      return null;
    }
  });
  const isBranchScoped = ["BRANCH_MANAGER", "OFFICER", "TELLER"].includes(currentUser?.role);
  const [activeTab, setActiveTab] = useState("bank");
  const [districtSearch, setDistrictSearch] = useState("");
  const [branchSearch, setBranchSearch] = useState("");
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const { data } = await api.get("/reports/summary");
      setSummary(data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load the report data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const bankMetrics = useMemo(() => metrics(summary || {}), [summary]);
  const districts = summary?.districts || [];
  const branches = summary?.branches || [];
  const dailyTransactions = summary?.dailyTransactions || [];

  const filteredDistricts = useMemo(() => {
    const q = districtSearch.trim().toLowerCase();
    return q ? districts.filter(d => d.district.toLowerCase().includes(q)) : districts;
  }, [districts, districtSearch]);

  const filteredBranches = useMemo(() => {
    const q = branchSearch.trim().toLowerCase();
    if (!q) return branches;
    return branches.filter(b =>
      [b.code, b.name, b.amharicName, b.district, b.region, b.solId]
        .filter(v => v !== null && v !== undefined)
        .some(v => String(v).toLowerCase().includes(q))
    );
  }, [branches, branchSearch]);

  const tabs = [
    { id: "bank",     label: isBranchScoped ? t.myBranch : t.bankLevel, icon: <HiChartBar className="w-4 h-4" /> },
    { id: "district", label: t.districtLevel, icon: <HiBuildingOffice2 className="w-4 h-4" /> },
    { id: "branch",   label: t.branchLevel,   icon: <HiUsers className="w-4 h-4" /> },
  ];

  return (
    <div>
      {/* Header */}
      <div className="flex items-start justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">{t.reportsTitle}</h1>
          <p className="text-gray-500 text-sm mt-1">{t.reportsSubtitle}</p>
        </div>
        <button
          onClick={load}
          disabled={loading}
          className="flex items-center gap-2 bg-white border border-gray-200 hover:border-amber-300 text-gray-600 hover:text-[#3d1209] text-sm font-medium px-3.5 py-2 rounded-xl transition-colors disabled:opacity-60"
        >
          <HiArrowPath className={`w-4 h-4 ${loading ? "animate-spin" : ""}`} />
          {t.refresh || "Refresh"}
        </button>
      </div>

      {error && (
        <div className="mb-5 p-4 bg-red-50 border border-red-200 rounded-xl text-sm text-red-700">{error}</div>
      )}

      {/* Tabs */}
      <div className="flex gap-1 bg-gray-100 p-1 rounded-xl mb-6 w-fit">
        {tabs.map(tab => (
          <button key={tab.id} onClick={() => setActiveTab(tab.id)}
            className={`flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-all ${
              activeTab === tab.id
                ? "bg-white text-[#3d1209] shadow-sm"
                : "text-gray-500 hover:text-gray-700"
            }`}>
            {tab.icon}{tab.label}
          </button>
        ))}
      </div>

      {loading ? (
        <Loading label="Loading live report data..." />
      ) : !summary ? (
        <div className="text-center py-16 text-gray-400 text-sm">No report data available.</div>
      ) : (
        <>
          {/* ── BANK LEVEL ── */}
          {activeTab === "bank" && (
            <div className="space-y-5">
              <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
                <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
                  <div>
                    <h2 className="font-semibold text-gray-800">{t.dailyActivity}</h2>
                    <p className="text-xs text-gray-400 mt-0.5">{t.lastSevenDays}</p>
                  </div>
                </div>
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="bg-gray-50 border-b border-gray-100">
                        {[t.dailyDate, t.transactionCount, t.transactionVolume, t.failedCount, t.failedAmount].map(label => (
                          <th key={label} className="px-4 py-3 text-left text-xs font-semibold text-gray-400 uppercase tracking-wide whitespace-nowrap">{label}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {dailyTransactions.map(day => (
                        <tr key={day.date} className="border-t border-gray-50">
                          <td className="px-4 py-3 font-medium text-gray-700 whitespace-nowrap">{day.date}</td>
                          <td className="px-4 py-3 font-mono text-gray-700">{day.transactionCount}</td>
                          <td className="px-4 py-3 font-mono text-gray-700">{money(day.transactionAmount)}</td>
                          <td className="px-4 py-3 font-mono text-red-600">{day.failedCount}</td>
                          <td className="px-4 py-3 font-mono text-red-600">{money(day.failedAmount)}</td>
                        </tr>
                      ))}
                      {dailyTransactions.length === 0 && (
                        <tr>
                          <td colSpan={5} className="px-4 py-8 text-center text-sm text-gray-400">{t.noTransactions}</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>

              {/* Summary counts */}
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
                <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5 flex items-center gap-4">
                  <div className="w-12 h-12 bg-gray-50 rounded-xl flex items-center justify-center flex-shrink-0">
                    <HiBuildingOffice2 className="w-6 h-6 text-gray-500" />
                  </div>
                  <div>
                    <div className="text-3xl font-bold font-mono text-gray-800">{summary.totalDistricts}</div>
                    <div className="text-sm text-gray-500 mt-0.5">{t.totalDistricts}</div>
                  </div>
                </div>
                <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5 flex items-center gap-4">
                  <div className="w-12 h-12 bg-gray-50 rounded-xl flex items-center justify-center flex-shrink-0">
                    <HiBuildingOffice2 className="w-6 h-6 text-gray-500" />
                  </div>
                  <div>
                    <div className="text-3xl font-bold font-mono text-gray-800">{summary.totalBranches}</div>
                    <div className="text-sm text-gray-500 mt-0.5">{t.totalBranches}</div>
                  </div>
                </div>
                <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5 flex items-center gap-4">
                  <div className="w-12 h-12 bg-gray-50 rounded-xl flex items-center justify-center flex-shrink-0">
                    <HiUsers className="w-6 h-6 text-gray-500" />
                  </div>
                  <div>
                    <div className="text-3xl font-bold font-mono text-gray-800">{summary.totalCustomers}</div>
                    <div className="text-sm text-gray-500 mt-0.5">{t.customersInSystem}</div>
                  </div>
                </div>
                <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5 flex items-center gap-4">
                  <div className="w-12 h-12 bg-gray-50 rounded-xl flex items-center justify-center flex-shrink-0">
                    <HiChartBar className="w-6 h-6 text-gray-500" />
                  </div>
                  <div>
                    <div className="text-3xl font-bold font-mono text-gray-800">{summary.totalAccounts}</div>
                    <div className="text-sm text-gray-500 mt-0.5">{t.metricTotal}</div>
                  </div>
                </div>
              </div>

              {/* Customer metrics */}
              <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6">
                <div className="flex items-center justify-between gap-4 mb-5">
                  <div className="flex items-center gap-3">
                    <div className="w-10 h-10 bg-gradient-to-br from-[#3d1209] to-[#5a1b0e] rounded-xl flex items-center justify-center">
                      <HiChartBar className="w-5 h-5 text-white" />
                    </div>
                    <div>
                      <h2 className="font-bold text-gray-800">{isBranchScoped ? t.myBranch : t.allBranches}</h2>
                      <p className="text-xs text-gray-400">{summary.totalBranches} {t.branches} · {summary.totalDistricts} {t.districts}</p>
                    </div>
                  </div>
                  <div className="text-right">
                    <div className="text-[11px] uppercase tracking-wide text-gray-400 font-semibold">Clear balance</div>
                    <div className="text-lg font-bold font-mono text-gray-800">{money(bankMetrics.balance)} ETB</div>
                  </div>
                </div>
                <MetricGrid m={bankMetrics} t={t} />
              </div>

              {/* Status breakdown bar */}
              <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6">
                <h3 className="font-semibold text-gray-700 mb-4 text-sm uppercase tracking-wide">{t.accountStatusBreakdown}</h3>
                {[
                  { label: t.metricActive,  value: bankMetrics.active,  color: "bg-green-500"  },
                  { label: t.metricFrozen,  value: bankMetrics.frozen,  color: "bg-red-400"    },
                  { label: t.metricDormant, value: bankMetrics.dormant, color: "bg-yellow-400" },
                  { label: t.closed,        value: bankMetrics.closed,  color: "bg-gray-300"   },
                ].map(row => {
                  const pct = bankMetrics.total ? Math.round((row.value / bankMetrics.total) * 100) : 0;
                  return (
                    <div key={row.label} className="mb-3">
                      <div className="flex justify-between text-sm mb-1">
                        <span className="text-gray-600 font-medium">{row.label}</span>
                        <span className="text-gray-400 font-mono">{row.value} ({pct}%)</span>
                      </div>
                      <div className="w-full bg-gray-100 rounded-full h-2">
                        <div className={`h-2 rounded-full ${row.color}`} style={{ width: `${pct}%` }} />
                      </div>
                    </div>
                  );
                })}
              </div>

              {/* District summary table */}
              <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
                <div className="px-6 py-4 border-b border-gray-100">
                  <h3 className="font-semibold text-gray-800">{t.districtsSummary}</h3>
                  <p className="text-xs text-gray-400 mt-0.5">{summary.totalDistricts} {t.districtAreas}</p>
                </div>
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="bg-gray-50 border-b border-gray-100">
                        {[t.tableDistrict, t.tableBranches, t.tableTotal, t.tableActive, t.tableFrozen, t.tableDormant, t.tableLien].map(h => (
                          <th key={h} className="px-4 py-3 text-left text-xs font-semibold text-gray-400 uppercase tracking-wide whitespace-nowrap">{h}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {districts.map(dist => (
                        <tr key={dist.district} className="border-t border-gray-50 hover:bg-gray-50/60 transition-colors">
                          <td className="px-4 py-3 font-medium text-gray-700">{dist.district}</td>
                          <td className="px-4 py-3 font-mono text-gray-500">{dist.branches}</td>
                          <td className="px-4 py-3 font-mono font-semibold text-gray-800">{dist.total}</td>
                          <td className="px-4 py-3 font-mono text-green-700">{dist.active}</td>
                          <td className="px-4 py-3 font-mono text-red-600">{dist.frozen}</td>
                          <td className="px-4 py-3 font-mono text-yellow-600">{dist.dormant}</td>
                          <td className="px-4 py-3 font-mono text-gray-500">{dist.lien}</td>
                        </tr>
                      ))}
                    </tbody>
                    <tfoot>
                      <tr className="bg-gray-50 border-t-2 border-gray-200">
                        <td className="px-4 py-3 font-bold text-gray-800">{t.tableTotal2}</td>
                        <td className="px-4 py-3 font-mono font-bold text-gray-800">{summary.totalBranches}</td>
                        <td className="px-4 py-3 font-mono font-bold text-gray-800">{bankMetrics.total}</td>
                        <td className="px-4 py-3 font-mono font-bold text-green-700">{bankMetrics.active}</td>
                        <td className="px-4 py-3 font-mono font-bold text-red-600">{bankMetrics.frozen}</td>
                        <td className="px-4 py-3 font-mono font-bold text-yellow-600">{bankMetrics.dormant}</td>
                        <td className="px-4 py-3 font-mono font-bold text-gray-500">{bankMetrics.lien}</td>
                      </tr>
                    </tfoot>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* ── DISTRICT LEVEL ── */}
          {activeTab === "district" && (
            <div className="space-y-4">
              <div className="flex items-center bg-white border-2 border-gray-200 rounded-xl px-4 gap-3 focus-within:border-[#3d1209] transition-all">
                <HiUsers className="text-gray-400 w-4 h-4 flex-shrink-0" />
                <input
                  type="text"
                  placeholder={t.districtSearchPlaceholder}
                  value={districtSearch}
                  onChange={e => setDistrictSearch(e.target.value)}
                  className="flex-1 py-3 text-sm text-gray-700 placeholder-gray-400 outline-none bg-transparent"
                />
                {districtSearch && (
                  <button onClick={() => setDistrictSearch("")} className="text-gray-300 hover:text-gray-500 text-lg leading-none">×</button>
                )}
              </div>

              {filteredDistricts.length === 0 ? (
                <div className="text-center py-16 text-gray-400 text-sm">
                  {t.noDistrictFound} "<span className="text-gray-600">{districtSearch}</span>"
                </div>
              ) : (
                filteredDistricts.map(dist => {
                  const m = metrics(dist);
                  return (
                    <div key={dist.district} className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5">
                      <div className="flex items-center justify-between mb-4">
                        <div className="flex items-center gap-3">
                          <div className="w-9 h-9 bg-gray-100 rounded-xl flex items-center justify-center">
                            <HiBuildingOffice2 className="w-4 h-4 text-gray-500" />
                          </div>
                          <div>
                            <div className="font-semibold text-gray-800 text-sm">{dist.district}</div>
                            <div className="text-xs text-gray-400">{m.total} {t.customersInSystem} · {dist.branches} {t.branches}</div>
                          </div>
                        </div>
                        <span className={`text-xs font-semibold px-2.5 py-1 rounded-full ${
                          m.active > 0 ? "bg-green-50 text-green-700" : "bg-gray-100 text-gray-400"
                        }`}>{m.active} {t.metricActive}</span>
                      </div>
                      <MetricGrid m={m} compact t={t} />
                    </div>
                  );
                })
              )}
            </div>
          )}

          {/* ── BRANCH LEVEL ── */}
          {activeTab === "branch" && (
            <div className="space-y-4">
              <div className="flex items-center bg-white border-2 border-gray-200 rounded-xl px-4 gap-3 focus-within:border-[#3d1209] transition-all">
                <HiUsers className="text-gray-400 w-4 h-4 flex-shrink-0" />
                <input
                  type="text"
                  placeholder={t.branchSearchPlaceholder}
                  value={branchSearch}
                  onChange={e => setBranchSearch(e.target.value)}
                  className="flex-1 py-3 text-sm text-gray-700 placeholder-gray-400 outline-none bg-transparent"
                />
                {branchSearch && (
                  <button onClick={() => setBranchSearch("")} className="text-gray-300 hover:text-gray-500 text-lg leading-none">×</button>
                )}
              </div>

              {!branchSearch ? (
                <div className="text-center py-16 text-gray-400">
                  <HiBuildingOffice2 className="w-12 h-12 mx-auto mb-3 text-gray-300" />
                  <p className="text-sm font-medium text-gray-500">{t.searchBranchPrompt}</p>
                  <p className="text-xs mt-1">{t.searchBranchSub}</p>
                </div>
              ) : filteredBranches.length === 0 ? (
                <div className="text-center py-16 text-gray-400 text-sm">
                  {t.noBranchFound} "<span className="text-gray-600">{branchSearch}</span>"
                </div>
              ) : (
                filteredBranches.map(branch => {
                  const m = metrics(branch);
                  return (
                    <div key={`${branch.solId}-${branch.code}`} className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5">
                      <div className="flex items-center justify-between mb-4">
                        <div className="flex items-center gap-3">
                          <div className="w-9 h-9 bg-gradient-to-br from-[#3d1209] to-[#5a1b0e] rounded-xl flex items-center justify-center text-white font-bold text-xs flex-shrink-0">
                            {(branch.code || "?")[0]}
                          </div>
                          <div>
                            <div className="font-semibold text-gray-800 text-sm">{branch.code}
                              {branch.amharicName && <span className="text-gray-400 font-normal ml-2">{branch.amharicName}</span>}
                            </div>
                            <div className="text-xs text-gray-400 font-mono">
                              SOL {branch.solId ?? "—"} · {branch.district}{branch.region ? ` · ${branch.region}` : ""}
                            </div>
                          </div>
                        </div>
                        <div className="text-right">
                          <div className="text-xs text-gray-400 font-mono">{m.total} {t.inSystem}</div>
                          <div className="text-[11px] text-gray-400">{money(m.balance)} ETB</div>
                        </div>
                      </div>
                      <MetricGrid m={m} compact t={t} />
                    </div>
                  );
                })
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}
