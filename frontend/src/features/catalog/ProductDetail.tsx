import { Origin } from '../agriculture/Origin'
import { useState, type FormEvent } from 'react'
import { ArrowRight, ArrowUpRight, CalendarDays, Expand, MapPin, Minus, Plus, ShoppingBag, Store } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton } from '../../components/Feedback'
import { ProduceImage } from '../../components/ProduceImage'
import { useApi } from '../../hooks/useApi'
import { useShop } from '../../hooks/useShop'
import type { Category, Farm, Product, Page } from '../../types/api'
import { date, money, unit } from '../../utils/format'
import { useAuth } from '../auth/AuthContext'
import { Verification, farmRegion } from './FarmCard'
import { Crumbs, ProductGrid } from './Listing'
import { WishButton } from './ProductCard'
import { Reviews, Rating } from './Reviews'
import './detail.css'

function Gallery({ product }: { product: Product }) {
  const [selected, setSelected] = useState(0)
  const [expanded, setExpanded] = useState(false)
  const image = <ProduceImage product={product} index={selected} />
  const many = product.images.length > 1
  return <section className="ag-gallery" aria-label="Product photos">
    {many && <div className="ag-thumbnails">
      {product.images.map((photo, index) => <button key={photo.storageKey} onClick={() => setSelected(index)}
        aria-label={`View photo ${index + 1} · ${photo.altText}`} aria-pressed={selected === index}>
        <ProduceImage product={product} index={index} />
      </button>)}
    </div>}
    <div className="ag-main-image">
      {image}
      <button aria-label="Enlarge product photo" className="icon-button" onClick={() => setExpanded(true)}>
        <Expand size={18} aria-hidden />
      </button>
    </div>
    {expanded && <Dialog title={product.name} className="ag-zoom" onClose={() => setExpanded(false)}>
      <div className="ag-zoom-image">{image}</div>
    </Dialog>}
  </section>
}

function Purchase({ product }: { product: Product }) {
  const { add, busy, loading } = useShop()
  const initial = Math.min(1, product.availableQty)
  const [text, setText] = useState(String(initial))
  const quantity = Number(text)
  const max = product.availableQty
  const kg = product.unit === 'KG'
  const step = kg ? .5 : 1
  function change(delta: number) {
    const next = Number((quantity + delta).toFixed(3))
    setText(String(Math.min(next > 0 ? next : initial, max)))
  }
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    void add(product, quantity)
  }
  if (!product.available) return <div className="ag-buy">
    <span>This harvest is sold out.</span><WishButton product={product} />
  </div>
  return <form onSubmit={submit}>
    <label htmlFor="ag-quantity">Quantity ({unit(product.unit)})</label>
    <div className="ag-buy">
      <div className="ag-stepper">
        <button type="button" aria-label="Decrease quantity" disabled={quantity <= step} onClick={() => change(-step)}>
          <Minus aria-hidden size={17} /></button>
        <input id="ag-quantity" type="number" required min={kg ? .001 : 1} max={max} step={kg ? .001 : 1}
          value={text} inputMode={kg ? 'decimal' : 'numeric'} onChange={e => setText(e.target.value)} />
        <button type="button" aria-label="Increase quantity" disabled={quantity >= max} onClick={() => change(step)}>
          <Plus aria-hidden size={17} /></button>
      </div>
      <button className="btn" disabled={busy || loading}>
        <ShoppingBag size={18} aria-hidden />Add to cart
      </button>
      <WishButton product={product} />
    </div>
  </form>
}

function Seller({ farm }: { farm: Farm }) {
  return <a className="ag-seller" href={'#farm/' + farm.slug}>
    <span><Store aria-hidden size={24} /></span>
    <div>
      <h2>{farm.farmName}</h2>
      <p><MapPin aria-hidden size={14} />{farmRegion(farm)}</p>
      <Verification farm={farm} />
    </div>
    <ArrowUpRight size={19} aria-hidden />
  </a>
}

function Related({ product }: { product: Product }) {
  const query = 'category=' + encodeURIComponent(product.category) + '&available=true'
  const { data, error, reload } = useApi<Page<Product>>('/products?size=5&' + query)
  const products = data?.items.filter(p => p.id !== product.id).slice(0, 4)
  if (error) return <Failure error={error} retry={reload} />
  if (!products?.length) return null
  return <section className="ag-related">
    <div className="ag-section-title"><h2>You may also like</h2>
      <a href={'#shop?' + query}>View all <ArrowRight size={17} aria-hidden /></a>
    </div>
    <ProductGrid products={products} />
  </section>
}

export function ProductDetail({ id }: { id: string }) {
  const { user } = useAuth()
  const [ratings,setRatings] = useState<Pick<Product,'reviewCount'|'averageRating'> | null>(null)
  const { data: product, loading, error, reload } = useApi<Product>('/products/' + id)
  const farm = useApi<Farm>(product ? '/farmers/' + encodeURIComponent(product.farmer) : null)
  const categories = useApi<Category[]>('/categories')
  if (loading) return <Skeleton count={2} />
  if (!product) return <><Crumbs current="Produce" parent={['#shop', 'Marketplace']} />
    <h1>Listing unavailable</h1><Failure error={error} retry={reload} /></>
  const category = categories.data?.find(c => c.slug === product.category)
  return <>
    <Crumbs current={product.name} parent={['#shop', 'Marketplace']} />
    <div className="ag-detail">
      <Gallery product={product} />
      <div className="ag-description">
        {category && <a className="ag-cat-link" href={'#shop?category=' + category.slug}>{category.name}</a>}
        <h1>{product.name}</h1>
        <Rating product={ratings ?? product} />
        <p className="ag-price"><strong>{money(product.price)}</strong> / {unit(product.unit)}</p>
        <p className="ag-story">{product.description}</p>
        <div className="ag-availability">
          <span className={product.available ? 'ag-stock' : 'ag-sold'}>
            {product.available ? `${product.availableQty} ${unit(product.unit)} in stock` : 'Sold out'}
          </span>
          {product.harvestDate && <span><CalendarDays size={16} aria-hidden />Harvested {date(product.harvestDate)}</span>}
        </div>
        {farm.loading && <Skeleton count={1} />}
        {farm.error && <Failure error={farm.error} retry={farm.reload} />}
        {farm.data && <>
          {farm.data.demo ? <p>Preview listing · Orders are disabled in demo mode.</p> :
            (!user || user.role === 'CUSTOMER') && <Purchase product={product} />}
          <Seller farm={farm.data} />
        </>}
      </div>
    </div>
    {farm.data && <Origin product={product} farm={farm.data}/>}
    <Reviews product={product} onChange={setRatings} />
    <Related product={product} />
  </>
}
