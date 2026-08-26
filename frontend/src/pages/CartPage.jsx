import { ArrowRight, Minus, PackageOpen, Plus, ShoppingBag, Trash2 } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import { useCart } from '../context/CartContext'
import { useToast } from '../context/ToastContext'
import { api } from '../lib/api'
import { currency } from '../lib/format'
import ProductVisual from '../components/ProductVisual'
import Button from '../components/Button'

export default function CartPage() {
  const { cart, update, remove, clear, refresh } = useCart()
  const { push } = useToast()
  const navigate = useNavigate()
  const [creating, setCreating] = useState(false)
  const change = async (item, quantity) => { try { await update(item.id, quantity) } catch (e) { push(e.message,'error') } }
  const createOrder = async () => {
    try {
      setCreating(true)
      const order = await api.createOrder()
      await refresh(true)
      push(`Order #${order.orderId} created.`, 'success')
      navigate(`/orders/${order.orderId}?pay=1`)
    } catch (e) { push(e.message,'error') } finally { setCreating(false) }
  }
  if (!cart.items?.length) return (
    <main className="store-bg min-h-[calc(100vh-72px)]"><div className="page-shell grid min-h-[620px] place-items-center py-16"><div className="text-center"><div className="mx-auto grid h-20 w-20 place-items-center rounded-[30px] border border-zinc-200 bg-white"><PackageOpen className="h-9 w-9 text-zinc-500"/></div><h1 className="mt-6 text-3xl font-black text-zinc-950">Your cart is quiet.</h1><p className="mt-2 text-sm text-zinc-500">Add something you actually want.</p><Link to="/shop"><Button variant="gradient" icon={ArrowRight} className="mt-7">Explore products</Button></Link></div></div></main>
  )
  return (
    <main className="store-bg min-h-[calc(100vh-72px)] pb-20"><div className="page-shell py-10 sm:py-14"><div className="mb-8 flex items-end justify-between"><div><div className="flex items-center gap-2 text-[10px] font-black uppercase tracking-[.2em] text-violet-600"><ShoppingBag className="h-4 w-4"/> Cart telemetry</div><h1 className="mt-2 text-4xl font-black tracking-tight text-zinc-950">Ready for checkout.</h1></div><button onClick={clear} className="text-xs font-bold text-zinc-500 hover:text-rose-300">Clear cart</button></div>
      <div className="grid gap-6 lg:grid-cols-[1fr_380px]"><div className="space-y-4">{cart.items.map((item)=><div key={item.id} className="glass grid gap-4 rounded-[28px] p-4 sm:grid-cols-[120px_1fr_auto] sm:items-center"><ProductVisual compact product={{id:item.productId,name:item.productName,category:item.productName}}/><div><h3 className="text-lg font-black text-zinc-950">{item.productName}</h3><p className="mt-1 text-sm text-zinc-500">{currency(item.price)} each</p><div className="mt-4 inline-flex items-center rounded-xl border border-zinc-200 bg-white"><button onClick={()=>item.quantity>1&&change(item,item.quantity-1)} className="p-2.5 text-zinc-600 hover:text-zinc-950"><Minus className="h-3.5 w-3.5"/></button><span className="w-9 text-center text-xs font-black">{item.quantity}</span><button onClick={()=>change(item,item.quantity+1)} className="p-2.5 text-zinc-600 hover:text-zinc-950"><Plus className="h-3.5 w-3.5"/></button></div></div><div className="flex items-center justify-between gap-5 sm:flex-col sm:items-end"><p className="text-xl font-black text-zinc-950">{currency(item.subtotal)}</p><button onClick={()=>remove(item.id)} className="rounded-xl border border-zinc-200 p-2.5 text-zinc-500 hover:border-rose-400/20 hover:bg-rose-500/10 hover:text-rose-300"><Trash2 className="h-4 w-4"/></button></div></div>)}</div>
      <aside className="glass-strong h-fit rounded-[32px] p-6 lg:sticky lg:top-24"><p className="text-[10px] font-black uppercase tracking-[.2em] text-violet-600">Order preview</p><div className="mt-6 space-y-3 text-sm"><div className="flex justify-between text-zinc-600"><span>Items</span><span>{cart.items.reduce((n,i)=>n+i.quantity,0)}</span></div><div className="flex justify-between text-zinc-600"><span>Shipping</span><span className="text-emerald-600">Included</span></div><div className="h-px bg-zinc-100"/><div className="flex items-end justify-between"><span className="font-bold text-zinc-950">Total</span><span className="text-3xl font-black tracking-tight text-zinc-950">{currency(cart.total)}</span></div></div><Button onClick={createOrder} loading={creating} variant="gradient" icon={ArrowRight} className="mt-7 w-full">Create order</Button><p className="mt-4 text-center text-[11px] leading-5 text-zinc-500">Creating the order consumes the cart. Payment starts on the next screen.</p></aside></div></div></main>
  )
}
