import { Link, NavLink, useNavigate } from 'react-router-dom'
import { LogOut, Menu, PackageCheck, Search, ShoppingBag, UserRound, X, Boxes } from 'lucide-react'
import { useState } from 'react'
import Logo from './Logo'
import { useAuth } from '../context/AuthContext'
import { useCart } from '../context/CartContext'
import { initials } from '../lib/format'

const navClass = ({ isActive }) => `px-3 py-2 text-sm font-semibold transition ${isActive ? 'text-zinc-950' : 'text-zinc-500 hover:text-zinc-950'}`

export default function Navbar() {
  const { authenticated, email, isAdmin, logout } = useAuth()
  const { count } = useCart()
  const [open, setOpen] = useState(false)
  const navigate = useNavigate()
  const signOut = () => { logout(); setOpen(false); navigate('/') }

  return (
    <header className="sticky top-0 z-50 border-b border-zinc-200/80 bg-[#f7f7f5]/92 backdrop-blur-xl">
      <div className="page-shell flex h-[72px] items-center justify-between gap-4">
        <Link to="/"><Logo /></Link>
        <nav className="hidden items-center gap-3 md:flex">
          <NavLink to="/shop" className={navClass}>Shop</NavLink>
          {authenticated && <NavLink to="/orders" className={navClass}>Orders</NavLink>}
          {isAdmin && <NavLink to="/admin/products" className={navClass}>Admin</NavLink>}
        </nav>
        <div className="flex items-center gap-2">
          <Link to="/shop" className="hidden rounded-xl p-2.5 text-zinc-500 transition hover:bg-white hover:text-zinc-950 sm:block"><Search className="h-4 w-4"/></Link>
          {authenticated && <Link to="/cart" className="relative rounded-xl border border-zinc-200 bg-white p-2.5 text-zinc-700 transition hover:border-zinc-300">
            <ShoppingBag className="h-4 w-4"/>{count>0&&<span className="absolute -right-2 -top-2 min-w-5 rounded-full bg-violet-600 px-1.5 py-0.5 text-center text-[10px] font-black text-white">{count}</span>}
          </Link>}
          {authenticated ? <>
            <div className="hidden items-center gap-2 rounded-xl border border-zinc-200 bg-white py-1.5 pl-1.5 pr-3 lg:flex"><div className="grid h-8 w-8 place-items-center rounded-lg bg-zinc-950 text-[11px] font-black text-white">{initials(email)}</div><div className="max-w-[150px]"><div className="truncate text-xs font-bold text-zinc-900">{email}</div><div className="text-[9px] uppercase tracking-[.16em] text-zinc-400">{isAdmin?'Admin':'Customer'}</div></div></div>
            <button onClick={signOut} className="hidden rounded-xl p-2.5 text-zinc-500 hover:bg-white hover:text-rose-600 lg:block"><LogOut className="h-4 w-4"/></button>
          </> : <div className="hidden items-center gap-2 sm:flex"><Link to="/login" className="rounded-xl px-4 py-2 text-sm font-bold text-zinc-700">Sign in</Link><Link to="/register" className="rounded-xl bg-zinc-950 px-4 py-2.5 text-sm font-black text-white">Create account</Link></div>}
          <button onClick={()=>setOpen(!open)} className="rounded-xl border border-zinc-200 bg-white p-2.5 text-zinc-700 md:hidden">{open?<X className="h-4 w-4"/>:<Menu className="h-4 w-4"/>}</button>
        </div>
      </div>
      {open&&<div className="border-t border-zinc-200 bg-white p-4 md:hidden"><div className="page-shell flex flex-col gap-1">
        <Link onClick={()=>setOpen(false)} to="/shop" className="flex items-center gap-3 rounded-xl p-3 font-semibold text-zinc-800 hover:bg-zinc-50"><Search className="h-4 w-4"/> Shop</Link>
        {authenticated&&<Link onClick={()=>setOpen(false)} to="/orders" className="flex items-center gap-3 rounded-xl p-3 font-semibold text-zinc-800 hover:bg-zinc-50"><PackageCheck className="h-4 w-4"/> Orders</Link>}
        {isAdmin&&<Link onClick={()=>setOpen(false)} to="/admin/products" className="flex items-center gap-3 rounded-xl p-3 font-semibold text-zinc-800 hover:bg-zinc-50"><Boxes className="h-4 w-4"/> Admin</Link>}
        {authenticated?<button onClick={signOut} className="flex items-center gap-3 rounded-xl p-3 text-left font-semibold text-rose-600 hover:bg-rose-50"><LogOut className="h-4 w-4"/> Sign out</button>:<><Link onClick={()=>setOpen(false)} to="/login" className="flex items-center gap-3 rounded-xl p-3 font-semibold text-zinc-800"><UserRound className="h-4 w-4"/> Sign in</Link><Link onClick={()=>setOpen(false)} to="/register" className="rounded-xl bg-zinc-950 p-3 text-center font-black text-white">Create account</Link></>}
      </div></div>}
    </header>
  )
}
