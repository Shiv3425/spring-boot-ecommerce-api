import { ArrowLeft, ShoppingBag } from 'lucide-react'
import { Link } from 'react-router-dom'
import Button from '../components/Button'
export default function NotFoundPage(){return <main className="store-bg grid min-h-[calc(100vh-72px)] place-items-center p-6 text-center"><div><ShoppingBag className="mx-auto h-11 w-11 text-violet-600"/><p className="mt-6 text-xs font-black uppercase tracking-[.2em] text-zinc-400">404 · page not found</p><h1 className="mt-2 text-5xl font-black text-zinc-950">This aisle doesn’t exist.</h1><p className="mt-3 text-sm text-zinc-500">Head back to ShopFusion and keep browsing.</p><Link to="/"><Button variant="gradient" icon={ArrowLeft} className="mt-7">Return home</Button></Link></div></main>}
