import { HiArrowPath } from "react-icons/hi2";

const TONES = {
  green: "bg-green-100 text-green-700 border-green-200",
  amber: "bg-amber-100 text-amber-700 border-amber-200",
  red: "bg-red-100 text-red-700 border-red-200",
  blue: "bg-blue-100 text-blue-700 border-blue-200",
  violet: "bg-violet-100 text-violet-700 border-violet-200",
  slate: "bg-slate-100 text-slate-700 border-slate-200",
  gray: "bg-gray-100 text-gray-600 border-gray-200",
  sky: "bg-sky-100 text-sky-700 border-sky-200",
};

const STAT_TONES = {
  amber: "from-amber-500 to-orange-600",
  green: "from-emerald-500 to-teal-600",
  blue: "from-sky-500 to-blue-600",
  red: "from-rose-500 to-red-600",
  violet: "from-violet-500 to-purple-600",
  slate: "from-slate-500 to-gray-700",
};

export function Badge({ tone = "gray", children }) {
  return (
    <span className={`inline-flex items-center gap-1 text-[11px] font-semibold px-2 py-0.5 rounded-full border ${TONES[tone] || TONES.gray}`}>
      {children}
    </span>
  );
}

export function PageHeader({ icon: Icon, title, subtitle, children }) {
  return (
    <div className="flex flex-wrap items-start justify-between gap-4 mb-6">
      <div className="flex items-center gap-3">
        {Icon && (
          <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-[#3d1209] to-amber-600 flex items-center justify-center shadow-lg shadow-amber-900/10 flex-shrink-0">
            <Icon className="w-6 h-6 text-white" />
          </div>
        )}
        <div>
          <h1 className="text-2xl font-bold text-gray-800">{title}</h1>
          {subtitle && <p className="text-gray-500 text-sm mt-0.5">{subtitle}</p>}
        </div>
      </div>
      <div className="flex items-center gap-2 flex-wrap">{children}</div>
    </div>
  );
}

export function StatCard({ icon: Icon, label, value, tone = "amber" }) {
  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-4 flex items-center gap-3">
      <div className={`w-10 h-10 rounded-xl bg-gradient-to-br ${STAT_TONES[tone] || STAT_TONES.amber} flex items-center justify-center flex-shrink-0`}>
        {Icon && <Icon className="w-5 h-5 text-white" />}
      </div>
      <div className="min-w-0">
        <div className="text-[11px] uppercase tracking-wide text-gray-400 font-semibold truncate">{label}</div>
        <div className="text-xl font-bold text-gray-800 leading-tight">{value}</div>
      </div>
    </div>
  );
}

export function RefreshButton({ onClick, loading, label = "Refresh" }) {
  return (
    <button
      type="button"
      onClick={onClick}
      disabled={loading}
      className="flex items-center gap-2 bg-white border border-gray-200 hover:border-amber-300 text-gray-600 hover:text-[#3d1209] text-sm font-medium px-3.5 py-2 rounded-xl transition-colors disabled:opacity-60"
    >
      <HiArrowPath className={`w-4 h-4 ${loading ? "animate-spin" : ""}`} />
      {label}
    </button>
  );
}

export function Spinner({ className = "w-4 h-4" }) {
  return <span className={`inline-block border-2 border-white/30 border-t-white rounded-full animate-spin ${className}`} />;
}

export function ErrorBanner({ message, onClose }) {
  if (!message) return null;
  return (
    <div className="mb-4 flex items-start justify-between gap-3 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
      <span>{message}</span>
      {onClose && (
        <button onClick={onClose} className="text-red-400 hover:text-red-600 font-bold leading-none">
          ×
        </button>
      )}
    </div>
  );
}

export function SuccessBanner({ message }) {
  if (!message) return null;
  return (
    <div className="mb-4 rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700">
      {message}
    </div>
  );
}

export function EmptyState({ icon: Icon, title, subtitle }) {
  return (
    <div className="text-center py-16 text-gray-400">
      {Icon && <Icon className="w-12 h-12 mx-auto mb-3 text-gray-300" />}
      <p className="text-base font-medium text-gray-500">{title}</p>
      {subtitle && <p className="text-sm mt-1">{subtitle}</p>}
    </div>
  );
}

export function Field({ label, children, hint }) {
  return (
    <label className="block">
      <span className="block text-xs font-semibold uppercase tracking-wide text-gray-500 mb-1.5">{label}</span>
      {children}
      {hint && <span className="block text-[11px] text-gray-400 mt-1">{hint}</span>}
    </label>
  );
}

export const inputClass =
  "w-full border-2 border-gray-200 rounded-xl px-3.5 py-2.5 text-sm text-gray-700 focus:outline-none focus:border-[#3d1209] transition-colors bg-white";

export function Modal({ title, subtitle, icon: Icon, onClose, children, wide }) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm p-4">
      <div className={`bg-white rounded-3xl shadow-2xl w-full ${wide ? "max-w-2xl" : "max-w-md"} overflow-hidden max-h-[90vh] flex flex-col`}>
        <div className="bg-gradient-to-br from-[#3d1209] to-[#7a2a15] px-6 py-5 flex items-center justify-between flex-shrink-0">
          <div className="flex items-center gap-3">
            {Icon && (
              <div className="w-10 h-10 rounded-2xl bg-white/15 flex items-center justify-center">
                <Icon className="w-5 h-5 text-white" />
              </div>
            )}
            <div>
              <div className="text-white font-semibold">{title}</div>
              {subtitle && <div className="text-amber-300/70 text-xs">{subtitle}</div>}
            </div>
          </div>
          <button onClick={onClose} className="text-white/60 hover:text-white text-2xl leading-none">×</button>
        </div>
        <div className="p-6 overflow-y-auto">{children}</div>
      </div>
    </div>
  );
}
