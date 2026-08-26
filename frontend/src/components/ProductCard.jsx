import { ArrowUpRight, Plus, ShoppingBag } from 'lucide-react'
import { useState } from 'react'
import { currency } from '../lib/format'
import ProductVisual from './ProductVisual'
import Button from './Button'

export default function ProductCard({ product, onAdd, onOpen }) {
  const [adding,setAdding]=useState(false)
  const unavailable=!product.available||Number(product.quantity)<=0
  const add=async(e)=>{e.stopPropagation();try{setAdding(true);await onAdd(product.id,1)}finally{setAdding(false)}}
  return <article onClick={()=>onOpen(product)} className="group cursor-pointer rounded-[26px] border border-zinc-200/90 bg-white p-3 transition duration-300 hover:-translate-y-1 hover:shadow-[0_18px_45px_rgba(24,24,27,.09)]">
    <ProductVisual product={product}/><div className="px-1 pb-1 pt-4"><div className="flex items-start justify-between gap-3"><div className="min-w-0"><p className="truncate text-[11px] font-bold uppercase tracking-[.13em] text-violet-600">{product.brand||'ShopFusion'}</p><h3 className="mt-1 truncate text-lg font-black tracking-tight text-zinc-950">{product.name}</h3></div><button className="rounded-xl p-2 text-zinc-400 transition group-hover:bg-zinc-100 group-hover:text-zinc-900"><ArrowUpRight className="h-4 w-4"/></button></div><p className="mt-2 line-clamp-2 min-h-10 text-sm leading-5 text-zinc-500">{product.description||'A useful everyday pick from the ShopFusion catalog.'}</p><div className="mt-5 flex items-center justify-between gap-3"><div><p className="text-xl font-black text-zinc-950">{currency(product.price)}</p><p className={`mt-1 text-[11px] font-semibold ${unavailable?'text-rose-500':'text-emerald-600'}`}>{unavailable?'Out of stock':`${product.quantity} in stock`}</p></div><Button onClick={add} disabled={unavailable} loading={adding} icon={unavailable?ShoppingBag:Plus} className="!px-3.5 !py-2.5">{unavailable?'Sold out':'Add'}</Button></div></div>
  </article>
}
