import { useState, type FormEvent } from 'react'
import { Leaf, Minus, Plus, Trash2 } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { ProduceImage } from '../../components/ProduceImage'
import { useShop } from '../../hooks/useShop'
import type { CartItem } from '../../types/api'
import { money, unit } from '../../utils/format'
import { FarmHeading } from './BuyerUI'
import { groupByFarm } from './presentation'

function Quantity({ item, product }: { item: CartItem; product: CartItem['listing'] }) {
  const [editing, setEditing] = useState(false)
  const { setQuantity, busy } = useShop()
  const step = item.unit === 'KG' ? 0.5 : 1
  const next = (delta: number) => Number((item.quantity + delta).toFixed(3))
  const atLimit = !product || next(step) > product.availableQty

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const quantity = Number(new FormData(event.currentTarget).get('quantity'))
    setEditing(false)
    if (Number.isFinite(quantity) && quantity > 0) void setQuantity(item.productId, quantity)
  }

  return <>
    <div className="by-counter">
      <button type="button" disabled={busy || !product?.available || item.quantity <= step} aria-label={'Decrease ' + item.name}
        onClick={() => setQuantity(item.productId, next(-step))}><Minus size={15} /></button>
      <button type="button" disabled={busy || !product?.available} aria-label={'Edit quantity of ' + item.name}
        title="Enter an exact quantity" onClick={() => setEditing(true)}>
        {item.quantity} {unit(item.unit)}
      </button>
      <button type="button" disabled={busy || atLimit} aria-label={'Increase ' + item.name}
        onClick={() => setQuantity(item.productId, next(step))}><Plus size={15} /></button>
    </div>
    {editing && <Dialog title="Edit quantity" onClose={() => setEditing(false)}>
      <form className="by-form" onSubmit={submit}>
        <label>{item.name} ({unit(item.unit)})
          <input name="quantity" type="number" inputMode={item.unit === 'KG' ? 'decimal' : 'numeric'}
            min={item.unit === 'KG' ? 0.001 : 1} step={item.unit === 'KG' ? 0.001 : 1}
            max={product?.availableQty ?? 999999999.999} defaultValue={item.quantity} required />
        </label>
        {product && <p>{product.availableQty} {unit(item.unit)} available</p>}
        <button className="btn" disabled={busy}>Update quantity</button>
      </form>
    </Dialog>}
  </>
}

export function CartItems({ items, review = false, onNavigate }: {
  items: CartItem[]; review?: boolean; onNavigate?: () => void
}) {
  const { busy, remove } = useShop()
  const groups = groupByFarm(items.map(item => {
    const product = item.listing
    return { item, product, farmer: product?.farmer ?? '' }
  }))

  return <div className="by-stack">
    {groups.map(([slug, lines]) => <section key={slug} className="by-cart-group">
      <FarmHeading slug={slug} onNavigate={onNavigate}>
        <span className="by-muted">{lines.length} {lines.length === 1 ? 'item' : 'items'}</span>
      </FarmHeading>
      {lines.map(({ item, product }) => <div className="by-line" key={item.productId}>
        <span className="by-thumb">{product ? <ProduceImage product={product} /> : <Leaf size={24} />}</span>
        <div className="by-line-desc">
          {product ? <a href={'#product/' + item.productId} onClick={onNavigate}>{item.name}</a> : <strong>{item.name}</strong>}
          <small>{review && <>{item.quantity} {unit(item.unit)} × </>}{money(item.price)} / {unit(item.unit)}</small>
          {!item.purchasable && <p className="by-error">
            {product?.available ? 'Only ' + product.availableQty + ' ' + unit(item.unit) + ' available.' : 'Unavailable in this quantity.'}
          </p>}
        </div>
        {!review && <Quantity item={item} product={product} />}
        <strong className="by-line-total">{money(item.subtotal)}</strong>
        {!review && <button type="button" className="icon-button by-remove" aria-label={'Remove ' + item.name}
          disabled={busy} onClick={() => remove(item.productId)}><Trash2 size={17} /></button>}
      </div>)}
    </section>)}
  </div>
}
