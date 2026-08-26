import { createContext, useCallback, useContext, useState } from 'react'
import { CheckCircle2, CircleAlert, Info, X } from 'lucide-react'

const ToastContext = createContext(null)

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const push = useCallback((message, type = 'info') => {
    const id = crypto.randomUUID?.() || `${Date.now()}-${Math.random()}`
    setToasts((items) => [...items, { id, message, type }])
    window.setTimeout(() => setToasts((items) => items.filter((item) => item.id !== id)), 4200)
  }, [])

  const remove = (id) => setToasts((items) => items.filter((item) => item.id !== id))

  return (
    <ToastContext.Provider value={{ push }}>
      {children}
      <div className="fixed right-4 top-20 z-[90] flex w-[min(92vw,390px)] flex-col gap-3">
        {toasts.map((toast) => {
          const Icon = toast.type === 'success' ? CheckCircle2 : toast.type === 'error' ? CircleAlert : Info
          const tone = toast.type === 'success' ? 'border-emerald-400/20 bg-emerald-500/10' : toast.type === 'error' ? 'border-rose-400/20 bg-rose-500/10' : 'border-violet-400/20 bg-violet-500/10'
          return (
            <div key={toast.id} className={`glass-strong flex items-start gap-3 rounded-2xl border p-4 shadow-card ${tone}`}>
              <Icon className="mt-0.5 h-5 w-5 shrink-0" />
              <p className="flex-1 text-sm font-medium text-slate-100">{toast.message}</p>
              <button onClick={() => remove(toast.id)} className="rounded-lg p-1 text-zinc-600 hover:bg-zinc-100 hover:text-zinc-950"><X className="h-4 w-4" /></button>
            </div>
          )
        })}
      </div>
    </ToastContext.Provider>
  )
}

export const useToast = () => useContext(ToastContext)
