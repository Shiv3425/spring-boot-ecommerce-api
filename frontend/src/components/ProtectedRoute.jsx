import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export function ProtectedRoute({ children }) {
  const { authenticated } = useAuth()
  const location = useLocation()
  return authenticated ? children : <Navigate to="/login" replace state={{ from: location }} />
}

export function AdminRoute({ children }) {
  const { authenticated, isAdmin } = useAuth()
  if (!authenticated) return <Navigate to="/login" replace />
  return isAdmin ? children : <Navigate to="/shop" replace />
}
