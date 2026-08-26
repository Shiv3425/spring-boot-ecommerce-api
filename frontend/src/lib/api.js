const API_BASE = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')
const TOKEN_KEY = 'shopfusion_token'

export class ApiError extends Error {
  constructor(message,status,body){super(message);this.name='ApiError';this.status=status;this.body=body}
}
const parseBody=async(response)=>{const text=await response.text();if(!text)return null;const type=response.headers.get('content-type')||'';if(type.includes('application/json')){try{return JSON.parse(text)}catch{return text}}return text}
export const request=async(path,options={})=>{
  const token=localStorage.getItem(TOKEN_KEY)
  const isForm=options.body instanceof FormData
  const headers={...(options.body!==undefined&&!isForm?{'Content-Type':'application/json'}:{}),...(token?{Authorization:`Bearer ${token}`}:{ }),...options.headers}
  const response=await fetch(`${API_BASE}${path}`,{...options,headers,body:options.body!==undefined&&!isForm&&typeof options.body!=='string'?JSON.stringify(options.body):options.body})
  const body=await parseBody(response)
  if(!response.ok){const validation=body?.errors?Object.values(body.errors).join(' · '):null;throw new ApiError(validation||body?.message||(typeof body==='string'?body:null)||`Request failed (${response.status})`,response.status,body)}
  return body
}
export const productImageUrl=(path)=>{if(!path)return null;if(/^https?:\/\//i.test(path))return path;return `${API_BASE}${path.startsWith('/')?'':'/'}${path}`}
export const api={
  register:(payload)=>request('/api/auth/register',{method:'POST',body:payload}), login:(payload)=>request('/api/auth/login',{method:'POST',body:payload}),
  products:(page=0,size=48)=>request(`/api/products?page=${page}&size=${size}&sort=id,desc`), searchProducts:(name)=>request(`/api/products/search?name=${encodeURIComponent(name)}`), product:(id)=>request(`/api/products/${id}`),
  createProduct:(payload)=>request('/api/products',{method:'POST',body:payload}), updateProduct:(id,payload)=>request(`/api/products/${id}`,{method:'PUT',body:payload}), archiveProduct:(id)=>request(`/api/products/${id}`,{method:'DELETE'}),
  uploadProductImage:(id,file)=>{const body=new FormData();body.append('image',file);return request(`/api/products/${id}/image`,{method:'PUT',body})}, removeProductImage:(id)=>request(`/api/products/${id}/image`,{method:'DELETE'}),
  cart:()=>request('/api/cart'), addToCart:(productId,quantity=1)=>request('/api/cart/items',{method:'POST',body:{productId,quantity}}), updateCartItem:(id,quantity)=>request(`/api/cart/items/${id}`,{method:'PUT',body:{quantity}}), removeCartItem:(id)=>request(`/api/cart/items/${id}`,{method:'DELETE'}), clearCart:()=>request('/api/cart',{method:'DELETE'}),
  createOrder:()=>request('/api/orders',{method:'POST'}), orders:()=>request('/api/orders'), order:(id)=>request(`/api/orders/${id}`), cancelOrder:(id)=>request(`/api/orders/${id}/cancel`,{method:'POST'}),
  createPayment:(orderId)=>request(`/api/payments/${orderId}`,{method:'POST'}), paymentStatus:(orderId)=>request(`/api/payments/${orderId}/status`), capturePayment:(orderId)=>request(`/api/payments/capture/${orderId}`,{method:'POST'}), cancelPayment:(orderId)=>request(`/api/payments/${orderId}/cancel`,{method:'POST'}),
}
export {API_BASE,TOKEN_KEY}
