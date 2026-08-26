import { ArrowUpRight, PackageSearch, RefreshCcw } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { api } from '../lib/api'
import { useToast } from '../context/ToastContext'
import { currency, shortDate } from '../lib/format'
import StatusBadge from '../components/StatusBadge'
import Button from '../components/Button'

export default function OrdersPage() {
  const { push } = useToast()
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const load = async () => { try { setLoading(true); setOrders(await api.orders()) } catch(e){push(e.message,'error')} finally {setLoading(false)} }
  useEffect(()=>{load()},[])
  return (
    <main className="store-bg min-h-[calc(100vh-72px)] pb-20"><div className="page-shell py-10 sm:py-14"><div className="mb-8 flex items-end justify-between gap-4"><div><p className="text-[10px] font-black uppercase tracking-[.2em] text-violet-600">Order archive</p><h1 className="mt-2 text-4xl font-black tracking-tight text-zinc-950">Every checkout, one timeline.</h1></div><Button onClick={load} loading={loading} variant="ghost" icon={RefreshCcw}>Refresh</Button></div>
      {loading && !orders.length ? <div className="space-y-4">{Array.from({length:4}).map((_,i)=><div key={i} className="glass h-32 animate-pulse rounded-[28px]"/>)}</div> : orders.length ? <div className="space-y-4">{orders.map((order)=><Link key={order.orderId} to={`/orders/${order.orderId}`} className="glass group grid gap-5 rounded-[30px] p-5 transition hover:-translate-y-0.5 hover:border-white/20 hover:bg-zinc-50 md:grid-cols-[100px_1fr_auto] md:items-center"><div className="grid h-20 w-20 place-items-center rounded-[24px] border border-zinc-200 bg-gradient-to-br from-violet-500/20 to-cyan-400/10"><span className="text-xl font-black text-zinc-950">#{order.orderId}</span></div><div><div className="flex flex-wrap items-center gap-2"><h3 className="text-lg font-black text-zinc-950">{order.items?.[0]?.productName || 'Order'}{order.items?.length>1?` +${order.items.length-1}`:''}</h3><StatusBadge value={order.status}/><StatusBadge value={order.paymentStatus}/></div><p className="mt-2 text-xs text-zinc-500">{shortDate(order.createdAt)} · {order.items?.reduce((n,i)=>n+i.quantity,0)||0} item(s)</p></div><div className="flex items-center justify-between gap-5 md:justify-end"><div className="text-right"><p className="text-[10px] font-black uppercase tracking-[.16em] text-zinc-500">Total</p><p className="mt-1 text-xl font-black text-zinc-950">{currency(order.totalAmount)}</p></div><div className="rounded-xl border border-zinc-200 p-2.5 text-zinc-500 transition group-hover:bg-zinc-100 group-hover:text-zinc-950"><ArrowUpRight className="h-4 w-4"/></div></div></Link>)}</div> : <div className="grid place-items-center rounded-[34px] border border-dashed border-zinc-200 py-20 text-center"><PackageSearch className="h-9 w-9 text-slate-600"/><h3 className="mt-5 text-xl font-black text-zinc-950">No orders yet</h3><p className="mt-2 text-sm text-zinc-500">Your first checkout will appear here.</p></div>}
    </div></main>
  )
}
