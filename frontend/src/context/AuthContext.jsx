import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { api } from '../lib/api'
import { decodeJwt } from '../lib/format'

const AuthContext = createContext(null)
const TOKEN_KEY = 'shopfusion_token'

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY))
  const claims = useMemo(() => (token ? decodeJwt(token) : null), [token])
  const expired = claims?.exp ? claims.exp * 1000 <= Date.now() : false
  const authenticated = Boolean(token && claims && !expired)

  useEffect(() => {
    if (token && (!claims || expired)) {
      localStorage.removeItem(TOKEN_KEY)
      setToken(null)
    }
  }, [token, claims, expired])

  const login = async (email, password) => {
    const result = await api.login({ email, password })
    localStorage.setItem(TOKEN_KEY, result.token)
    setToken(result.token)
    return result
  }

  const register = (payload) => api.register(payload)

  const logout = () => {
    localStorage.removeItem(TOKEN_KEY)
    setToken(null)
  }

  const value = {
    token: authenticated ? token : null,
    authenticated,
    claims: authenticated ? claims : null,
    email: authenticated ? claims?.sub : null,
    role: authenticated ? claims?.role : null,
    isAdmin: authenticated && claims?.role === 'ADMIN',
    login,
    register,
    logout,
  }

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
