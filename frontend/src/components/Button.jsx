import { LoaderCircle } from 'lucide-react'

export default function Button({ children, className = '', variant = 'primary', loading = false, icon: Icon, ...props }) {
  const variants = {
    primary: 'bg-zinc-950 text-white hover:bg-zinc-800 shadow-[0_8px_22px_rgba(24,24,27,.16)]',
    gradient: 'bg-violet-600 text-white hover:bg-violet-700 shadow-[0_8px_22px_rgba(124,58,237,.22)]',
    ghost: 'border border-zinc-200 bg-white text-zinc-800 hover:bg-zinc-50 hover:border-zinc-300',
    danger: 'border border-rose-200 bg-rose-50 text-rose-700 hover:bg-rose-100',
  }
  return (
    <button {...props} className={`inline-flex items-center justify-center gap-2 rounded-xl px-4 py-3 text-sm font-bold transition duration-200 disabled:cursor-not-allowed disabled:opacity-50 active:scale-[.98] ${variants[variant]} ${className}`} disabled={loading || props.disabled}>
      {loading ? <LoaderCircle className="h-4 w-4 animate-spin" /> : Icon ? <Icon className="h-4 w-4" /> : null}
      {children}
    </button>
  )
}
