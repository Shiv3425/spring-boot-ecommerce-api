export default function StatusBadge({ value = 'UNKNOWN' }) {
  const v = String(value).toUpperCase()
  const styles = v === 'PAID' || v === 'COMPLETED'
    ? 'border-emerald-400/20 bg-emerald-500/10 text-emerald-200'
    : v === 'APPROVED'
      ? 'border-cyan-400/20 bg-cyan-500/10 text-cyan-200'
      : v === 'CANCELLED' || v === 'FAILED' || v === 'VOIDED'
        ? 'border-rose-400/20 bg-rose-500/10 text-rose-200'
        : v === 'CAPTURING'
          ? 'border-amber-400/20 bg-amber-500/10 text-amber-200'
          : 'border-violet-400/20 bg-violet-500/10 text-violet-700'
  return <span className={`inline-flex rounded-full border px-2.5 py-1 text-[10px] font-black uppercase tracking-[.14em] ${styles}`}>{v.replaceAll('_', ' ')}</span>
}
