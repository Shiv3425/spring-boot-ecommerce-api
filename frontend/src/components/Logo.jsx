export default function Logo({ compact = false, dark = false }) {
  return (
    <div className="flex items-center gap-3">
      <div className="relative grid h-10 w-10 place-items-center rounded-xl bg-zinc-950 shadow-[0_10px_24px_rgba(24,24,27,.18)]">
        <svg viewBox="0 0 40 40" className="h-7 w-7" aria-hidden="true">
          <path d="M8 12.5 20 6l12 6.5-12 6.4L8 12.5Z" fill="#fff"/>
          <path d="M8 18.1 20 24.5l12-6.4v8.4L20 33 8 26.5v-8.4Z" fill="#8b5cf6"/>
          <path d="M20 18.9v14.1" stroke="#fff" strokeWidth="2" strokeLinecap="round"/>
        </svg>
      </div>
      {!compact && (
        <div>
          <div className={`text-[18px] font-black tracking-[-.03em] ${dark ? 'text-white' : 'text-zinc-950'}`}>ShopFusion</div>
          <div className={`-mt-0.5 text-[9px] font-bold uppercase tracking-[.22em] ${dark ? 'text-zinc-400' : 'text-zinc-500'}`}>find it. love it.</div>
        </div>
      )}
    </div>
  )
}
