import { Navigate, Route, Routes } from 'react-router-dom'
import Navbar from './components/Navbar'
import { AdminRoute, ProtectedRoute } from './components/ProtectedRoute'
import LandingPage from './pages/LandingPage'
import AuthPage from './pages/AuthPage'
import ShopPage from './pages/ShopPage'
import CartPage from './pages/CartPage'
import OrdersPage from './pages/OrdersPage'
import OrderDetailPage from './pages/OrderDetailPage'
import AdminProductsPage from './pages/AdminProductsPage'
import NotFoundPage from './pages/NotFoundPage'

export default function App() {
  return <div className="min-h-screen bg-[#f7f7f5] text-zinc-900"><Navbar/><Routes>
    <Route path="/" element={<LandingPage/>}/>
    <Route path="/login" element={<AuthPage mode="login"/>}/>
    <Route path="/register" element={<AuthPage mode="register"/>}/>
    <Route path="/shop" element={<ShopPage/>}/>
    <Route path="/cart" element={<ProtectedRoute><CartPage/></ProtectedRoute>}/>
    <Route path="/orders" element={<ProtectedRoute><OrdersPage/></ProtectedRoute>}/>
    <Route path="/orders/:id" element={<ProtectedRoute><OrderDetailPage/></ProtectedRoute>}/>
    <Route path="/admin/products" element={<AdminRoute><AdminProductsPage/></AdminRoute>}/>
    <Route path="*" element={<NotFoundPage/>}/>
  </Routes></div>
}
