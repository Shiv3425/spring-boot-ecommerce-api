import { ArrowRight, LockKeyhole, Mail, ShieldCheck, Sparkles, UserRound } from 'lucide-react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import Logo from '../components/Logo'
import Button from '../components/Button'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'

export default function AuthPage({ mode = 'login' }) {
  const isLogin = mode === 'login'
  const { login, register } = useAuth()
  const { push } = useToast()
  const navigate = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [loading, setLoading] = useState(false)
  const update = (e) => setForm((f) => ({ ...f, [e.target.name]: e.target.value }))
  const submit = async (e) => {
    e.preventDefault()
    try {
      setLoading(true)
      if (isLogin) {
        await login(form.email, form.password)
        push('Welcome back to ShopFusion.', 'success')
        navigate(location.state?.from?.pathname || '/shop', { replace: true })
      } else {
        await register(form)
        push('Account created. Sign in to enter the store.', 'success')
        navigate('/login', { replace: true })
      }
    } catch (error) { push(error.message, 'error') } finally { setLoading(false) }
  }
  return (
    <main className="store-bg min-h-[calc(100vh-72px)]">
      <div className="page-shell grid min-h-[calc(100vh-72px)] items-center gap-10 py-10 lg:grid-cols-2">
        <div className="hidden lg:block">
          <div className="max-w-lg"><div className="mb-8"><Logo /></div><div className="inline-flex items-center gap-2 rounded-full border border-violet-400/20 bg-violet-500/10 px-4 py-2 text-[10px] font-black uppercase tracking-[.2em] text-violet-700"><Sparkles className="h-4 w-4"/> Access portal</div><h1 className="mt-6 text-6xl font-black leading-[.98] tracking-[-.05em] text-zinc-950">A store that feels<br/><span className="text-violet-600">alive.</span></h1><p className="mt-6 text-base leading-7 text-zinc-600">Your credentials unlock real inventory, real order state and sandbox PayPal payments from the Spring Boot API.</p><div className="mt-10 grid gap-3">{['JWT token stays in your browser','Role-aware admin controls','Errors are translated into useful feedback'].map((x)=><div key={x} className="flex items-center gap-3 text-sm text-zinc-600"><div className="grid h-8 w-8 place-items-center rounded-xl bg-emerald-500/10"><ShieldCheck className="h-4 w-4 text-emerald-600"/></div>{x}</div>)}</div></div>
        </div>
        <div className="mx-auto w-full max-w-md">
          <div className="glass-strong rounded-[36px] p-6 shadow-card sm:p-8">
            <div className="lg:hidden"><Logo /></div>
            <h2 className="mt-8 text-3xl font-black tracking-tight text-zinc-950 lg:mt-0">{isLogin ? 'Welcome back.' : 'Create your store.'}</h2>
            <p className="mt-2 text-sm text-zinc-500">{isLogin ? 'Sign in to continue shopping.' : 'A new account starts with the USER role.'}</p>
            <form onSubmit={submit} className="mt-8 space-y-5">
              {!isLogin && <div><label className="label">Name</label><div className="relative"><UserRound className="absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-600"/><input required minLength={2} name="name" value={form.name} onChange={update} className="input-field !pl-11" placeholder="Apoorva" /></div></div>}
              <div><label className="label">Email</label><div className="relative"><Mail className="absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-600"/><input required type="email" name="email" value={form.email} onChange={update} className="input-field !pl-11" placeholder="you@example.com" /></div></div>
              <div><label className="label">Password</label><div className="relative"><LockKeyhole className="absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-600"/><input required minLength={6} type="password" name="password" value={form.password} onChange={update} className="input-field !pl-11" placeholder="••••••••" /></div></div>
              <Button type="submit" loading={loading} variant="gradient" icon={ArrowRight} className="w-full">{isLogin ? 'Enter ShopFusion' : 'Create account'}</Button>
            </form>
            <p className="mt-6 text-center text-sm text-zinc-500">{isLogin ? 'New here?' : 'Already registered?'} <Link className="font-bold text-violet-600 hover:text-violet-700" to={isLogin ? '/register' : '/login'}>{isLogin ? 'Create an account' : 'Sign in'}</Link></p>
          </div>
        </div>
      </div>
    </main>
  )
}
