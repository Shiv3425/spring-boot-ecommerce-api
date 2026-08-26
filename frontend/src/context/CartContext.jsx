import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { api } from '../lib/api'
import { useAuth } from './AuthContext'
import { useToast } from './ToastContext'

const CartContext = createContext(null)

export function CartProvider({ children }) {
  const { authenticated } = useAuth()
  const { push } = useToast()
  const [cart, setCart] = useState({ items: [], total: 0 })
  const [loading, setLoading] = useState(false)

  const refresh = async (silent = false) => {
    if (!authenticated) {
      setCart({ items: [], total: 0 })
      return
    }
    if (!silent) setLoading(true)
    try {
      setCart((await api.cart()) || { items: [], total: 0 })
    } catch (error) {
      if (error.status === 404) setCart({ items: [], total: 0 })
      else if (!silent) push(error.message, 'error')
    } finally {
      if (!silent) setLoading(false)
    }
  }

  useEffect(() => { refresh(true) }, [authenticated])

  const add = async (productId, quantity = 1) => {
    const result = await api.addToCart(productId, quantity)
    setCart(result)
    push('Added to your ShopFusion cart.', 'success')
  }
  const update = async (id, quantity) => setCart(await api.updateCartItem(id, quantity))
  const remove = async (id) => { await api.removeCartItem(id); await refresh(true); push('Item removed.', 'info') }
  const clear = async () => { await api.clearCart(); setCart({ items: [], total: 0 }); push('Cart cleared.', 'info') }

  const count = useMemo(() => (cart.items || []).reduce((sum, item) => sum + Number(item.quantity || 0), 0), [cart])

  return <CartContext.Provider value={{ cart, loading, count, refresh, add, update, remove, clear }}>{children}</CartContext.Provider>
}

export const useCart = () => useContext(CartContext)
