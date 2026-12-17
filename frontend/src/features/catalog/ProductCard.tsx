import { Heart, Plus, Store } from 'lucide-react'
import { ProduceImage } from '../../components/ProduceImage'
import { useShop } from '../../hooks/useShop'
import type { Product } from '../../types/api'
import { date, money, unit } from '../../utils/format'
import { useAuth } from '../auth/AuthContext'
import { useFarms } from './useFarms'
import { Rating } from './Reviews'
import './cards.css'

export function WishButton({ product }: { product: Product }) {
  const { wishlist, loading, busy, toggle } = useShop()
  const saved = wishlist.some(item => item.id === product.id)
  const label = saved ? 'Remove from wishlist' : 'Save to wishlist'
  return <button type="button" className="ag-wish" aria-pressed={saved} aria-label={label + ' · ' + product.name}
    title={label} disabled={loading || busy} onClick={() => void toggle(product)}>
    <Heart aria-hidden size={19} fill={saved ? 'currentColor' : 'none'} />
  </button>
}

export function ProductCard({ product }: { product: Product }) {
  const { user } = useAuth()
  const { loading, busy, add } = useShop()
  const { farms, loading: lookingUpFarm, error } = useFarms()
  const farm = farms.find(f => f.slug === product.farmer)
  // An old wishlist entry can refer to a listing that is no longer public.
  const listed = !product.archived && product.published && !product.moderated && (product.available || !!farm || lookingUpFarm || !!error)
  const customer = !user || user.role === 'CUSTOMER'
  const canShop = customer && !farm?.demo && (!!user || !lookingUpFarm)
  const image = <ProduceImage product={product} />
  const url = '#product/' + product.id
  const quantity = Math.min(product.availableQty, 1)
  const addLabel = `Add ${quantity} ${unit(product.unit)} of ${product.name} to cart`
  return <article className="ag-card">
    <div className="ag-card-media">
      {listed ? <a href={url} aria-label={'View ' + product.name} tabIndex={-1}>{image}</a> : image}
      {!product.available ? <span className="ag-card-off">{listed ? 'Sold out' : 'Unavailable'}</span>
        : farm?.demo && <span className="ag-card-off">Demo</span>}
      {canShop && <WishButton product={product} />}
    </div>
    <div className="ag-card-copy">
      <h3>{listed ? <a href={url}>{product.name}</a> : product.name}</h3>
      {farm && <a className="ag-card-seller" href={'#farm/' + farm.slug}>
        <Store aria-hidden size={14} /><span>{farm.farmName}</span>
      </a>}
      <Rating product={product} />
      <div className="ag-card-fresh">
        {product.available && <span className="ag-stock">In stock</span>}
        {product.harvestDate && <time dateTime={product.harvestDate}>Harvested {date(product.harvestDate)}</time>}
      </div>
      <div className="ag-card-base">
        <p><strong>{money(product.price)}</strong> / {unit(product.unit)}</p>
        {canShop && product.available && <button type="button" className="ag-add" disabled={loading || busy}
          aria-label={addLabel} title={addLabel} onClick={() => void add(product, quantity)}>
          <Plus size={21} aria-hidden />
        </button>}
      </div>
    </div>
  </article>
}
