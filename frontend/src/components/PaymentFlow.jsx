import { useEffect, useRef, useState } from 'react'
import { CheckCircle2, ExternalLink, LoaderCircle, ShieldCheck, X } from 'lucide-react'
import { api } from '../lib/api'
import { useToast } from '../context/ToastContext'
import Button from './Button'
import StatusBadge from './StatusBadge'

export default function PaymentFlow({ orderId, onClose, onComplete }) {
  const { push } = useToast()
  const [status, setStatus] = useState('CREATING')
  const [approvalUrl, setApprovalUrl] = useState(null)
  const [busy, setBusy] = useState(true)
  const [message, setMessage] = useState('Creating your secure PayPal checkout…')
  const captureStarted = useRef(false)
  const popup = useRef(null)

  const openPayPal = (url) => {
    if (!url) return
    const next = window.open(url, 'shopfusion_paypal', 'noopener,noreferrer')
    if (!next) push('Popup blocked. Use the “Open PayPal” button.', 'info')
    else popup.current = next
  }

  useEffect(() => {
    let alive = true
    let timer
    const start = async () => {
      try {
        const payment = await api.createPayment(orderId)
        if (!alive) return
        setStatus(payment.status || 'CREATED')
        setApprovalUrl(payment.approvalUrl)
        setBusy(false)
        setMessage('Approve the order in PayPal. This screen will detect it automatically.')
        if (payment.status === 'COMPLETED') { onComplete?.(); return }
        if (payment.approvalUrl) openPayPal(payment.approvalUrl)

        timer = window.setInterval(async () => {
          try {
            const check = await api.paymentStatus(orderId)
            if (!alive) return
            setStatus(check.status || 'UNKNOWN')
            if (check.approvalUrl) setApprovalUrl(check.approvalUrl)
            if (check.status === 'COMPLETED') {
              window.clearInterval(timer)
              setMessage('Payment completed. Your order is secured.')
              push('Payment complete — order is paid.', 'success')
              onComplete?.()
              return
            }
            if (check.status === 'APPROVED' && !captureStarted.current) {
              captureStarted.current = true
              setBusy(true)
              setMessage('Approval detected. Capturing payment securely…')
              window.clearInterval(timer)
              const result = await api.capturePayment(orderId)
              if (!alive) return
              setStatus('COMPLETED')
              setBusy(false)
              setMessage(result || 'Payment captured successfully.')
              push('Payment complete — order is paid.', 'success')
              onComplete?.()
            }
          } catch (error) {
            if (error.status === 502) setMessage('PayPal is temporarily unreachable. We will keep your order safe; retry status shortly.')
          }
        }, 2500)
      } catch (error) {
        if (!alive) return
        setBusy(false)
        setStatus('FAILED')
        setMessage(error.message)
        push(error.message, 'error')
      }
    }
    start()
    return () => { alive = false; window.clearInterval(timer) }
  }, [orderId])

  const manualCheck = async () => {
    try {
      setBusy(true)
      const check = await api.paymentStatus(orderId)
      setStatus(check.status)
      if (check.status === 'APPROVED') {
        const result = await api.capturePayment(orderId)
        setStatus('COMPLETED')
        setMessage(result)
        onComplete?.()
      } else setMessage(`PayPal status: ${check.status}. Complete approval in the PayPal tab.`)
    } catch (error) { setMessage(error.message); push(error.message, 'error') } finally { setBusy(false) }
  }

  return (
    <div className="fixed inset-0 z-[85] grid place-items-center bg-zinc-950/55 p-4 backdrop-blur-xl">
      <div className="glass-strong relative w-full max-w-lg overflow-hidden rounded-[36px] p-6 shadow-2xl sm:p-8">
        <div className="absolute -right-24 -top-24 h-56 w-56 rounded-full bg-violet-500/20 blur-3xl" />
        <button onClick={onClose} className="absolute right-5 top-5 z-10 rounded-xl border border-zinc-200 p-2 text-zinc-600 hover:bg-zinc-100 hover:text-zinc-950"><X className="h-4 w-4" /></button>
        <div className="relative">
          <div className="mb-6 grid h-16 w-16 place-items-center rounded-[22px] border border-zinc-200 bg-gradient-to-br from-[#003087] via-[#0070ba] to-[#009cde] shadow-glow">{status === 'COMPLETED' ? <CheckCircle2 className="h-8 w-8 text-zinc-950" /> : <ShieldCheck className="h-8 w-8 text-zinc-950" />}</div>
          <div className="flex items-center gap-3"><h2 className="text-2xl font-black tracking-tight text-zinc-950">PayPal secure lane</h2><StatusBadge value={status} /></div>
          <p className="mt-3 text-sm leading-6 text-zinc-600">Order #{orderId} · {message}</p>
          <div className="my-7 rounded-3xl border border-zinc-200 bg-white p-5">
            <div className="flex items-center justify-between"><span className="text-xs font-bold uppercase tracking-[.16em] text-zinc-500">Live payment signal</span>{busy && <LoaderCircle className="h-4 w-4 animate-spin text-violet-600" />}</div>
            <div className="mt-4 flex items-center gap-3"><span className={`status-dot h-3 w-3 rounded-full ${status === 'COMPLETED' ? 'bg-emerald-400' : status === 'FAILED' ? 'bg-rose-400' : 'bg-violet-400 animate-pulse'}`} /><span className="text-sm font-semibold text-zinc-800">{status === 'COMPLETED' ? 'Transaction completed' : status === 'FAILED' ? 'Needs attention' : 'Watching PayPal for approval'}</span></div>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            {approvalUrl && status !== 'COMPLETED' && <Button onClick={() => openPayPal(approvalUrl)} icon={ExternalLink} variant="gradient">Open PayPal</Button>}
            <Button onClick={manualCheck} loading={busy} variant="ghost" className={approvalUrl && status !== 'COMPLETED' ? '' : 'sm:col-span-2'}>{status === 'COMPLETED' ? 'Refresh order' : 'Check now'}</Button>
          </div>
          <p className="mt-5 text-center text-[11px] leading-5 text-zinc-500">Keep this tab open. After you approve in PayPal, ShopFusion detects approval and triggers the backend capture automatically.</p>
        </div>
      </div>
    </div>
  )
}
