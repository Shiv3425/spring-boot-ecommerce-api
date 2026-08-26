import { ImageOff, Package } from 'lucide-react'
import { useState } from 'react'
import { productImageUrl } from '../lib/api'

export default function ProductVisual({ product, compact = false }) {
  const [failed, setFailed] = useState(false)
  const src = productImageUrl(product?.imageUrl)
  const showImage = Boolean(src && !failed)

  return (
    <div className={`relative overflow-hidden ${compact ? 'h-24 rounded-2xl' : 'aspect-[4/3] rounded-[22px]'} border border-zinc-200 bg-[#f1f1ef]`}>
      {showImage ? (
        <img src={src} alt={product?.name || 'Product'} onError={() => setFailed(true)} className="h-full w-full object-cover transition duration-500 group-hover:scale-[1.035]" loading="lazy" />
      ) : (
        <div className="grid h-full place-items-center bg-gradient-to-br from-zinc-100 to-violet-50 p-6 text-center">
          <div><div className={`mx-auto grid ${compact ? 'h-12 w-12 rounded-xl' : 'h-20 w-20 rounded-2xl'} place-items-center bg-white shadow-sm`}><Package className={`${compact?'h-5 w-5':'h-8 w-8'} text-violet-500`}/></div>{!compact&&<p className="mt-3 flex items-center justify-center gap-1 text-[10px] font-bold uppercase tracking-[.14em] text-zinc-400"><ImageOff className="h-3 w-3"/> Image coming soon</p>}</div>
        </div>
      )}
      {!compact && product?.category && <span className="absolute left-3 top-3 rounded-full bg-white/92 px-2.5 py-1 text-[10px] font-bold text-zinc-700 shadow-sm backdrop-blur">{product.category}</span>}
    </div>
  )
}
