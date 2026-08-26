import { ArrowLeft, CreditCard, PackageCheck, RotateCcw, ShieldCheck, XCircle } from 'lucide-react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { api } from '../lib/api'
import { useToast } from '../context/ToastContext'
import { currency, shortDate, DEFAULT_CURRENCY } from '../lib/format'
import ProductVisual from '../components/ProductVisual'
import StatusBadge from '../components/StatusBadge'
import Button from '../components/Button'
import PaymentFlow from '../components/PaymentFlow'

export default function OrderDetailPage() {
  const { id } = useParams()
  const [params, setParams] = useSearchParams()
  const { push } = useToast()
  const [order, setOrder] = useState(null)
  const [loading, setLoading] = useState(true)
  const [paymentOpen, setPaymentOpen] = useState(params.get('pay') === '1')
  const [cancelling, setCancelling] = useState(false)
  const load = async () => { try { setOrder(await api.order(id)) } catch(e){push(e.message,'error')} finally {setLoading(false)} }
  useEffect(()=>{load()},[id])
  useEffect(()=>{ if(params.get('pay')==='1'){setPaymentOpen(true); setParams({}, {replace:true})}},[])
  const cancel = async () => {
    try { setCancelling(true); if (order.paymentStatus === 'NOT_STARTED') await api.cancelOrder(id); else await api.cancelPayment(id); push('Order cancelled.', 'info'); await load() } catch(e){push(e.message,'error')} finally {setCancelling(false)}
  }
  if (loading) return <main className="store-bg min-h-[calc(100vh-72px)]"><div className="page-shell py-14"><div className="glass h-[500px] animate-pulse rounded-[36px]"/></div></main>
  if (!order) return null
  const canPay = order.status === 'PENDING'
  const canCancel = order.status === 'PENDING' && order.paymentStatus !== 'CAPTURING'
  return (
    <main className="store-bg min-h-[calc(100vh-72px)] pb-20"><div className="page-shell py-10 sm:py-14"><Link to="/orders" className="inline-flex items-center gap-2 text-sm font-bold text-zinc-500 hover:text-zinc-950"><ArrowLeft className="h-4 w-4"/> All orders</Link>
      <div className="mt-6 grid gap-6 lg:grid-cols-[1fr_390px]"><section><div className="glass rounded-[34px] p-6 sm:p-8"><div className="flex flex-col gap-5 sm:flex-row sm:items-start sm:justify-between"><div><p className="text-[10px] font-black uppercase tracking-[.2em] text-violet-600">Order #{order.orderId}</p><h1 className="mt-2 text-3xl font-black tracking-tight text-zinc-950">Order transmission</h1><p className="mt-2 text-sm text-zinc-500">Created {shortDate(order.createdAt)}</p></div><div className="flex flex-wrap gap-2"><StatusBadge value={order.status}/><StatusBadge value={order.paymentStatus}/></div></div>
        <div className="mt-8 space-y-3">{order.items.map((item)=><div key={item.id} className="grid gap-4 rounded-[24px] border border-white/[0.08] bg-white/[0.035] p-3 sm:grid-cols-[92px_1fr_auto] sm:items-center"><ProductVisual compact product={{id:item.productId,name:item.productName,category:item.productName}}/><div><h3 className="font-black text-zinc-950">{item.productName}</h3><p className="mt-1 text-xs text-zinc-500">{item.quantity} × {currency(item.price)}</p></div><p className="text-lg font-black text-zinc-950">{currency(item.subtotal)}</p></div>)}</div></div>
        <div className="mt-6 glass rounded-[34px] p-6"><p className="text-[10px] font-black uppercase tracking-[.2em] text-zinc-500">State machine</p><div className="mt-6 grid gap-4 sm:grid-cols-4">{[
          ['PENDING','Order created', order.status !== 'CANCELLED'],
          ['CREATED','PayPal created', !['NOT_STARTED','CANCELLED'].includes(order.paymentStatus)],
          ['APPROVED','Buyer approved', ['APPROVED','CAPTURING','COMPLETED'].includes(order.paymentStatus)],
          ['COMPLETED','Paid', order.status==='PAID'],
        ].map(([code,label,active],i)=><div key={code} className={`rounded-2xl border p-4 ${active?'border-violet-400/20 bg-violet-500/10':'border-zinc-200 bg-white/[0.025] opacity-45'}`}><div className={`h-2.5 w-2.5 rounded-full ${active?'bg-violet-300':'bg-slate-700'}`}/><p className="mt-4 text-xs font-black text-zinc-950">{label}</p><p className="mt-1 text-[9px] font-bold uppercase tracking-[.16em] text-zinc-500">{code}</p></div>)}</div></div>
      </section>
      <aside className="space-y-4"><div className="glass-strong rounded-[32px] p-6 lg:sticky lg:top-24"><div className="flex items-center gap-3"><div className="grid h-11 w-11 place-items-center rounded-2xl bg-violet-500/10"><PackageCheck className="h-5 w-5 text-violet-600"/></div><div><p className="text-xs font-black text-zinc-950">Order total</p><p className="text-[10px] text-zinc-500">PayPal currency: {DEFAULT_CURRENCY}</p></div></div><p className="mt-6 text-4xl font-black tracking-tight text-zinc-950">{currency(order.totalAmount)}</p><div className="mt-6 h-px bg-zinc-100"/>
        {canPay ? <Button onClick={()=>setPaymentOpen(true)} variant="gradient" icon={CreditCard} className="mt-6 w-full">{order.paymentStatus==='NOT_STARTED'?'Pay with PayPal':'Resume payment'}</Button> : order.status==='PAID' ? <div className="mt-6 flex items-center gap-3 rounded-2xl border border-emerald-400/20 bg-emerald-500/10 p-4 text-sm font-bold text-emerald-200"><ShieldCheck className="h-5 w-5"/> Payment secured</div> : null}
        {canCancel && <Button onClick={cancel} loading={cancelling} variant="danger" icon={XCircle} className="mt-3 w-full">Cancel order</Button>}
        <Button onClick={load} variant="ghost" icon={RotateCcw} className="mt-3 w-full">Refresh state</Button>
        <p className="mt-5 text-[11px] leading-5 text-zinc-500">The backend re-checks PayPal and inventory before changing your order to PAID.</p></div></aside></div>
      {paymentOpen && <PaymentFlow orderId={Number(id)} onClose={()=>setPaymentOpen(false)} onComplete={async()=>{await load(); setTimeout(()=>setPaymentOpen(false),1200)}}/>}
    </div></main>
  )
}
