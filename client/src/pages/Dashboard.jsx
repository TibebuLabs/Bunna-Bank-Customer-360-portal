import { useState, useRef, useCallback, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import {
  HiMagnifyingGlass, HiBuildingLibrary, HiChartBar, HiCodeBracket,
  HiUserCircle, HiCpuChip, HiWifi, HiLockOpen, HiChatBubbleLeftRight,
  HiUsers, HiClipboardDocumentList, HiSparkles, HiBellAlert,
} from "react-icons/hi2";
import CustomerCard from "../components/CustomerCard";
import TransactionTable from "../components/TransactionTable";
import Reports from "./Reports";
import Branches from "./Branches";
import Profile from "./Profile";
import Settings from "./Settings";
import UserMenu from "../components/UserMenu";
import ITSupport from "./ITSupport";
import RegisterBranch from "./RegisterBranch";
import NetworkInfo from "./NetworkInfo";
import Unlock from "./Unlock";
import Sms from "./Sms";
import ChannelAlerts from "./ChannelAlerts";
import Users from "./Users";
import Audit from "./Audit";
import { useLang } from "../i18n/LanguageContext";
import api from "../api/axios";

export default function Dashboard() {
  const navigate = useNavigate();
  const { t } = useLang();
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("user") || "{}");
    } catch {
      return {};
    }
  });
  const inputRef = useRef(null);
  const suggestionTimer = useRef(null);

  const [activePage, setActivePage] = useState("search");
  const [userMenuPage, setUserMenuPage] = useState(null);
  const [query, setQuery] = useState("");
  const [showDropdown, setShowDropdown] = useState(false);
  const [customers, setCustomers] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [loading, setLoading] = useState(false);
  const [txnLoading, setTxnLoading] = useState(false);
  const [searched, setSearched] = useState(false);
  const [searchError, setSearchError] = useState("");
  const [suggestions, setSuggestions] = useState([]);

  // Refresh the profile from the server so role/permission changes are reflected.
  useEffect(() => {
    let alive = true;
    api.get("/auth/me")
      .then(({ data }) => {
        if (!alive || !data?.user) return;
        setUser(data.user);
        localStorage.setItem("user", JSON.stringify(data.user));
      })
      .catch(() => {});
    return () => { alive = false; };
  }, []);

  useEffect(() => () => {
    if (suggestionTimer.current) clearTimeout(suggestionTimer.current);
  }, []);

  const hasPermissions = Array.isArray(user.permissions) && user.permissions.length > 0;
  const can = useCallback(
    (permission) => !permission || !hasPermissions || user.permissions.includes(permission),
    [hasPermissions, user.permissions]
  );

  const resetResults = () => {
    setSearched(false);
    setCustomers([]);
    setSelectedCustomer(null);
    setTransactions([]);
    setSearchError("");
  };

  const runSearch = async (input) => {
    const raw = (input || "").trim();
    if (!raw) return;
    if (suggestionTimer.current) clearTimeout(suggestionTimer.current);
    setShowDropdown(false);
    setSuggestions([]);
    setLoading(true);
    setSearched(true);
    setSearchError("");
    setCustomers([]);
    setSelectedCustomer(null);
    setTransactions([]);

    try {
      const { data } = await api.get(`/customers/search?q=${encodeURIComponent(raw)}`);
      const results = data.customers || [];
      setCustomers(results);
      if (results.length === 1) await loadTransactions(results[0]);
    } catch (err) {
      if (err.response?.status !== 401) {
        setSearchError(err.response?.data?.message || "Search failed. Check that the backend is running.");
      }
    } finally {
      setLoading(false);
    }
  };

  const loadTransactions = async (customer) => {
    setSelectedCustomer(customer);
    setTxnLoading(true);
    try {
      const { data } = await api.get(`/customers/transactions?accountNo=${encodeURIComponent(customer.FORACID)}`);
      setTransactions(data.transactions || []);
    } catch (err) {
      if (err.response?.status !== 401) {
        setSearchError(err.response?.data?.message || "Could not load transactions.");
      }
      setTransactions([]);
    } finally {
      setTxnLoading(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!(query || "").trim()) return;
    runSearch(query);
  };

  const handleSuggestionClick = (customer) => {
    setQuery(customer.FORACID);
    runSearch(customer.FORACID);
    inputRef.current?.blur();
  };

  const handleInputChange = (e) => {
    const val = e.target.value;
    setQuery(val);
    setShowDropdown(true);
    if (searched) resetResults();

    if (suggestionTimer.current) clearTimeout(suggestionTimer.current);
    const trimmed = val.trim();
    if (trimmed.length < 2) {
      setSuggestions([]);
      return;
    }
    suggestionTimer.current = setTimeout(async () => {
      try {
        const { data } = await api.get(`/customers/search?q=${encodeURIComponent(trimmed)}`);
        setSuggestions((data.customers || []).slice(0, 6));
      } catch {
        setSuggestions([]);
      }
    }, 250);
  };

  const handleLogout = async () => {
    try {
      await api.post("/auth/logout");
    } catch {
      /* the token is cleared regardless */
    }
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    navigate("/login");
  };

  const navItems = [
    { key: "search", label: t.navSearch, icon: HiMagnifyingGlass, perm: "customer:view" },
    { key: "reports", label: t.navReports, icon: HiChartBar, perm: "report:view" },
    { key: "unlock", label: t.navUnlock || "Unlock CBS Users", icon: HiLockOpen, perm: "account:unlock:view" },
    { key: "sms", label: t.navSms || "SMS Center", icon: HiChatBubbleLeftRight, perm: "sms:view" },
    { key: "alerts", label: t.navAlerts || "Channel Alerts", icon: HiBellAlert, perm: "alert:view" },
    { key: "branches", label: t.navBranches, icon: HiCodeBracket, perm: "customer:view" },
    { key: "users", label: t.navUsers || "Users & Roles", icon: HiUsers, perm: "user:manage" },
    { key: "audit", label: t.navAudit || "Audit Trail", icon: HiClipboardDocumentList, perm: "audit:view" },
    { key: "itsupport", label: t.navITSupport, icon: HiCpuChip },
    { key: "networkinfo", label: t.navNetworkInfo, icon: HiWifi },
  ].filter((item) => {
    const role = user.role;
    if (["OFFICER", "TELLER"].includes(role)) {
      return ["search", "reports", "unlock", "branches"].includes(item.key) && can(item.perm);
    }
    if (role === "BRANCH_MANAGER") {
      return !["users", "audit", "networkinfo"].includes(item.key);
    }
    if (["IT_ADMIN", "SUPER_ADMIN"].includes(role)) return true;
    return can(item.perm);
  });

  return (
    <div className="min-h-screen flex bg-gray-100">
      {/* Sidebar */}
      <aside className="w-64 min-h-screen bg-gradient-to-b from-[#3d1209] to-[#2d0d07] flex flex-col fixed top-0 left-0 bottom-0 z-10">
        <div className="flex items-center gap-3 px-5 py-6 border-b border-white/10">
          <div className="w-10 h-10 bg-gradient-to-br from-amber-400 to-amber-600 rounded-xl flex items-center justify-center flex-shrink-0">
            <HiBuildingLibrary className="text-white w-5 h-5" />
          </div>
          <div>
            <div className="text-white font-bold text-base leading-tight">{t.appName}</div>
            <div className="text-amber-300/70 text-xs">{t.appSub}</div>
          </div>
        </div>
        <nav className="flex-1 px-3 py-5 space-y-1 overflow-y-auto">
          {navItems.map(({ key, label, icon: Icon }) => (
            <NavItem
              key={key}
              icon={<Icon className="w-4 h-4" />}
              label={label}
              active={activePage === key}
              onClick={() => { setActivePage(key); setUserMenuPage(null); }}
            />
          ))}
        </nav>
        <div className="px-4 py-4 border-t border-white/10">
          <div className="text-[10px] uppercase tracking-wide text-amber-300/50 mb-1">Signed in as</div>
          <div className="text-xs text-white/80 font-medium truncate">{user.fullName || user.username || "Staff"}</div>
          <div className="text-[11px] text-amber-300/60 truncate">{user.roleLabel || user.role || "Officer"}</div>
        </div>
      </aside>

      {/* Main */}
      <main className="ml-64 flex-1 p-8">
        <div className="flex items-center justify-end mb-4">
          <UserMenu user={user} onLogout={handleLogout} onNavigate={(page) => setUserMenuPage(page)} />
        </div>

        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-amber-200 bg-gradient-to-r from-amber-50 to-orange-50 px-4 py-3">
          <div className="flex items-center gap-2 text-xs text-amber-800">
            <HiSparkles className="w-4 h-4 text-amber-600 flex-shrink-0" />
            <span>
              <span className="font-semibold">Demo environment</span> — signed in as{" "}
              <span className="font-semibold">{user.roleLabel || user.role || "Officer"}</span>. All customers, requests and SMS are seeded and safe to explore.
            </span>
          </div>
          {hasPermissions && (
            <div className="flex flex-wrap gap-1">
              {user.permissions.slice(0, 4).map((p) => (
                <span key={p} className="text-[10px] font-mono bg-white/70 border border-amber-200 text-amber-700 px-1.5 py-0.5 rounded">
                  {p}
                </span>
              ))}
            </div>
          )}
        </div>

        {userMenuPage === "profile" && (
          <>
            <div className="flex items-center gap-3 mb-6">
              <button onClick={() => setUserMenuPage(null)} className="text-xs text-gray-400 hover:text-gray-600">{t.back}</button>
              <span className="text-gray-300">/</span>
              <span className="text-sm font-semibold text-gray-700">{t.myProfile}</span>
            </div>
            <Profile user={user} />
          </>
        )}
        {userMenuPage === "settings" && (
          <>
            <div className="flex items-center gap-3 mb-6">
              <button onClick={() => setUserMenuPage(null)} className="text-xs text-gray-400 hover:text-gray-600">{t.back}</button>
              <span className="text-gray-300">/</span>
              <span className="text-sm font-semibold text-gray-700">{t.settings}</span>
            </div>
            <Settings />
          </>
        )}
        {userMenuPage === "notifications" && (
          <>
            <div className="flex items-center gap-3 mb-6">
              <button onClick={() => setUserMenuPage(null)} className="text-xs text-gray-400 hover:text-gray-600">{t.back}</button>
              <span className="text-gray-300">/</span>
              <span className="text-sm font-semibold text-gray-700">{t.notifications}</span>
            </div>
            <div className="max-w-2xl mx-auto bg-white rounded-3xl shadow-sm border border-gray-100 p-10 text-center text-gray-400">
              <span className="text-5xl">🔔</span>
              <p className="mt-4 font-medium text-gray-600">{t.noNotifications}</p>
              <p className="text-sm mt-1">{t.allCaughtUp}</p>
            </div>
          </>
        )}

        {!userMenuPage && activePage === "search" && (
          <>
            <div className="flex items-start justify-between mb-8">
              <div>
                <h1 className="text-2xl font-bold text-gray-800">{t.customerLookup}</h1>
                <p className="text-gray-500 text-sm mt-1">{t.searchSubtitle}</p>
              </div>
              <div className="hidden md:flex items-center gap-2 bg-amber-50 border border-amber-200 rounded-xl px-4 py-2 text-xs text-amber-700">
                <span className="font-semibold">Demo:</span> Try searching <span className="font-mono bg-amber-100 px-1 rounded">Tibebu</span> or <span className="font-mono bg-amber-100 px-1 rounded">0911234567</span>
              </div>
            </div>

            <form onSubmit={handleSubmit} className="flex gap-3 mb-8">
              <div className="flex-1 relative">
                <div className="flex items-center bg-white border-2 border-gray-200 rounded-xl px-4 gap-3 focus-within:border-[#3d1209] transition-all">
                  <HiMagnifyingGlass className="text-gray-400 w-4 h-4 flex-shrink-0" />
                  <input
                    ref={inputRef}
                    type="text"
                    placeholder={t.searchPlaceholder}
                    value={query}
                    onChange={handleInputChange}
                    onFocus={() => query.trim().length >= 2 && setShowDropdown(true)}
                    onBlur={() => setTimeout(() => setShowDropdown(false), 150)}
                    className="flex-1 py-3.5 text-sm text-gray-700 placeholder-gray-400 outline-none bg-transparent"
                  />
                  {query && (
                    <button type="button" onClick={() => {
                      setQuery(""); setShowDropdown(false); setSuggestions([]);
                      resetResults();
                    }} className="text-gray-300 hover:text-gray-500 text-lg leading-none">×</button>
                  )}
                </div>

                {showDropdown && suggestions.length > 0 && (
                  <div className="absolute top-full left-0 right-0 mt-1 bg-white border border-gray-200 rounded-xl shadow-lg z-20 overflow-hidden">
                    {suggestions.map((c, i) => (
                      <button key={`${c.FORACID}-${i}`} type="button" onMouseDown={() => handleSuggestionClick(c)}
                        className="w-full flex items-center gap-3 px-4 py-3 hover:bg-gray-50 transition-colors text-left border-b border-gray-50 last:border-0">
                        <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-[#3d1209] to-[#5a1b0e] flex items-center justify-center text-white font-bold text-sm flex-shrink-0">
                          {(c.ACCT_NAME || "?")[0]}
                        </div>
                        <div className="flex-1 min-w-0">
                          <div className="text-sm font-medium text-gray-800 truncate">{c.ACCT_NAME}</div>
                          <div className="text-xs text-gray-400 font-mono">{c.FORACID} · {c.PHONE_NO}</div>
                        </div>
                        <span className={`text-xs font-semibold px-2 py-0.5 rounded-full ${
                          c.ACCT_STATUS === "A" ? "bg-green-100 text-green-700" :
                          c.ACCT_STATUS === "F" ? "bg-red-100 text-red-700" :
                          c.ACCT_STATUS === "D" ? "bg-yellow-100 text-yellow-700" :
                          "bg-gray-100 text-gray-500"
                        }`}>{c.ACCT_STATUS === "A" ? "ACTIVE" : c.ACCT_STATUS === "F" ? "FROZEN" : c.ACCT_STATUS === "D" ? "DORMANT" : "CLOSED"}</span>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              <button type="submit" disabled={loading}
                className="bg-[#3d1209] hover:bg-[#5a1b0e] text-white font-semibold px-7 rounded-xl text-sm transition-colors disabled:opacity-60 flex items-center gap-2">
                {loading
                  ? <><div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />{t.searching}</>
                  : t.search}
              </button>
            </form>

            {searchError && (
              <div className="mb-6 p-4 bg-red-50 border border-red-200 rounded-xl text-sm text-red-700">{searchError}</div>
            )}

            {!searched && !loading && !searchError && (
              <div className="text-center py-20 text-gray-400">
                <HiMagnifyingGlass className="w-14 h-14 mx-auto mb-4 text-gray-300" />
                <p className="text-base font-medium text-gray-500">{t.searchPromptTitle}</p>
                <p className="text-sm mt-1">{t.searchPromptSub}</p>
                <p className="text-xs mt-3 text-amber-600">Demo: search for <span className="font-mono font-semibold">Tibebu</span>, <span className="font-mono font-semibold">Tigist</span>, or <span className="font-mono font-semibold">0911234567</span></p>
              </div>
            )}

            {searched && !loading && customers.length === 0 && !searchError && (
              <div className="text-center py-20 text-gray-400">
                <HiUserCircle className="w-16 h-16 mx-auto mb-4 text-gray-300" />
                <p className="text-base">{t.noCustomerFound} &ldquo;<span className="text-gray-600 font-medium">{query}</span>&rdquo;</p>
                <p className="text-sm mt-2">{t.tryDifferent}</p>
              </div>
            )}

            {searched && customers.length > 0 && (
              <div className="mb-8">
                {customers.length > 1 && (
                  <p className="text-sm text-gray-500 mb-4">{customers.length} {t.accountsFound}</p>
                )}
                <div className="grid grid-cols-1 xl:grid-cols-2 gap-5">
                  {customers.map((c, i) => (
                    <CustomerCard key={`${c.FORACID}-${i}`} customer={c}
                      isSelected={selectedCustomer?.FORACID === c.FORACID}
                      onClick={() => loadTransactions(c)} />
                  ))}
                </div>
              </div>
            )}

            {selectedCustomer && (
              <TransactionTable transactions={transactions} loading={txnLoading} accountNo={selectedCustomer.FORACID} />
            )}
          </>
        )}

        {!userMenuPage && activePage === "reports" && <Reports />}
        {!userMenuPage && activePage === "unlock" && <Unlock />}
        {!userMenuPage && activePage === "sms" && <Sms />}
        {!userMenuPage && activePage === "alerts" && <ChannelAlerts />}
        {!userMenuPage && activePage === "branches" && <Branches />}
        {!userMenuPage && activePage === "users" && <Users />}
        {!userMenuPage && activePage === "audit" && <Audit />}
        {!userMenuPage && activePage === "registerbranch" && <RegisterBranch onBack={() => setActivePage("branches")} />}
        {!userMenuPage && activePage === "itsupport" && <ITSupport />}
        {!userMenuPage && activePage === "networkinfo" && <NetworkInfo />}
      </main>
    </div>
  );
}

function NavItem({ icon, label, active, onClick }) {
  return (
    <button onClick={onClick}
      className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm cursor-pointer transition-all text-left ${
        active ? "bg-white/15 text-white font-medium" : "text-white/50 hover:bg-white/10 hover:text-white/80"
      }`}>
      <span className={active ? "text-amber-400" : ""}>{icon}</span>
      <span className="truncate">{label}</span>
    </button>
  );
}
