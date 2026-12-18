import { api } from '../../services/api'
import { useEffect, useRef, useState } from 'react'
import { ArrowLeft, ArrowRight, Check, CircleHelp, ShoppingBasket, Trash2 } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import { useShop } from '../../hooks/useShop'
import type { Address } from '../../types/api'
import { money } from '../../utils/format'
import { AddressBook } from './Addresses'
import { Empty, Note } from './BuyerUI'
import { CartItems } from './CartItems'
import { addresses, failureMessage, placeOrder } from './purchases'
import { checkoutIntent, type Intent } from './presentation'

function Steps({ review }: { review: boolean }) {
  return <ol className="by-steps" aria-label="Checkout steps">
    {['Cart', 'Review', 'Confirmation'].map((name, i) => {
      const current = review ? 1 : 0
      return <li key={name} aria-current={i === current ? 'step' : undefined} className={i <= current ? 'is-done' : ''}>
        <span>{i < current ? <Check size={14} /> : i + 1}</span>{name}
      </li>
    })}
  </ol>
}

function ClearCart() {
  const [open, setOpen] = useState(false)
  const { busy, clear } = useShop()
  return <>
    <button className="by-link" onClick={() => setOpen(true)} disabled={busy}>
      <Trash2 size={15} /> Clear cart
    </button>
    {open && <Dialog title="Empty your cart?" onClose={() => setOpen(false)}>
      <div className="by-confirm">
        <p>This removes all items from your cart.</p>
        <button className="btn by-danger" onClick={() => { setOpen(false); void clear() }}>Remove all items</button>
        <button className="btn secondary" onClick={() => setOpen(false)}>Keep shopping</button>
      </div>
    </Dialog>}
  </>
}

export function Checkout({ review }: { review: boolean }) {
  const { cart, error, refresh, busy, loading } = useShop()
  const book = useApi<Address[]>(review ? addresses : null)
  const [addressId, setAddressId] = useState<number>()
  const selected = book.data?.find(row => row.id === addressId) ?? book.data?.find(row => row.primary)
  const [submitting, setSubmitting] = useState(false)
  const [problem, setProblem] = useState('')
  const intent = useRef<Intent | null>(null)
  const placing = useRef(false)
  const live = useRef(false)

  useEffect(() => {
    live.current = true
    if (review) void refresh()
    return () => { live.current = false }
  }, [refresh, review])

  const [applied,setApplied]=useState<{code:string;total:number;discount:number;signature:string}>()
  const [discountError,setDiscountError]=useState('')
  const [checking,check]=useState(false)
  const signature=JSON.stringify(cart)
  const promo=applied?.signature===signature?applied:undefined
  const ready = cart?.items.every(line => line.purchasable)
  const canPlace = !checking && (!applied || !!promo) && ready && selected && !book.loading && !book.error && !busy && !submitting && !loading
  async function submit() {
    if (!canPlace || !selected || !cart || placing.current) return
    placing.current = true
    setSubmitting(true)
    setProblem('')
    try {
      intent.current = checkoutIntent(intent.current, cart, selected,promo?.code)
      const order = await placeOrder(selected.id, intent.current.key,promo?.code)
      if (live.current) location.hash = 'confirmation/' + order.id
      void refresh()
    } catch (reason) {
      setProblem(failureMessage(reason))
      await refresh()
      placing.current = false
      setSubmitting(false)
    }
  }

  const back = <a className="by-link" href={review ? '#cart' : '#shop'}><ArrowLeft size={15} />
    {review ? 'Back to cart' : 'Continue shopping'}</a>
  return <section className="by-shop">
    <div className="by-bar by-shop-head">
      <h1>{review ? 'Review your order' : 'Your shopping cart'}</h1>
      <Steps review={review} />
    </div>
    {error ? <Failure error={error} retry={refresh} /> : !cart || loading ? <Skeleton count={3} />
      : !cart.items.length ? <div className="by-panel">
        {problem && <p className="by-error" role="alert">{problem} <a href="#account/orders">Check order history before trying again</a>.</p>}
        <Empty icon={ShoppingBasket} title="Your cart is empty" shop>
          Choose fresh produce from the marketplace to start an order.
        </Empty>
      </div> :
        <div className={'by-checkout' + (review ? ' by-review' : '')}>
          <div className="by-stack">
            {review && <div className="by-panel">
              {book.error ? <Failure error={book.error} retry={book.reload} />
                : book.loading || !book.data ? <Skeleton /> :
                  <AddressBook entries={book.data} selected={selected?.id} reload={book.reload} disabled={submitting}
                    onSelect={id => { setAddressId(id); setProblem('') }} />}
            </div>}
            <div className="by-bar">
              <h2 className="by-subhead">{review ? 'Items by farm' : 'Cart items'} ({cart.items.length})</h2>
              {review ? <a className="by-link" href="#cart">Edit cart</a> : <ClearCart />}
            </div>
            <CartItems items={cart.items} review={review} />
            {back}
          </div>
          <aside className="by-summary">
            <h2>Order summary</h2>
            <div className="by-costs">
              {cart.items.map(line => <div key={line.productId}>
                <span>{line.name}<small>{line.quantity} {line.unit.toLowerCase()}</small></span>
                <strong>{money(line.subtotal)}</strong>
              </div>)}
            </div>
            {review && (applied ? <output className="field-offer">
              {promo?<strong>{promo.code} · Saving {money(promo.discount)}</strong>:<p>Your cart changed. Remove and reapply this code.</p>}
              <button className="field-link" disabled={submitting} onClick={()=>setApplied(undefined)}>Remove code</button>
            </output>:<form className="field-coupon" onSubmit={async e=>{
              e.preventDefault()
              const code=String(new FormData(e.currentTarget).get('code')).trim().toUpperCase()
              setDiscountError('')
              if (!code) {setDiscountError('Enter a coupon code.'); return}
              check(true)
              setProblem('')
              try {
                const result=await api<{total:number;discount:number}>('/me/discount','POST',{code})
                setApplied({...result,signature,code})
              } catch(e) {setDiscountError(failureMessage(e))} finally {check(false)}
            }}>
              <input name="code" disabled={checking || submitting} aria-invalid={!!discountError} aria-describedby={discountError?"coupon-error":undefined} onChange={()=>setDiscountError("")} required maxLength={24} aria-label="Coupon code" placeholder="Coupon code"/>
              <button className="btn secondary small" disabled={checking||submitting}>{checking?'Checking…':'Apply'}</button>
              {discountError && <p className="by-error" role="alert" id="coupon-error">{discountError}</p>}
            </form>)}
            <div className="by-bar by-amount" aria-live="polite"><span>Order total</span><strong>{money(promo?.total??cart.total)}</strong></div>
            {review ? <p className="by-demo"><CircleHelp size={18} />
              Demonstration order. Stock will be updated, but no payment will be taken.</p> : <Note />}
            {!ready && <p className="by-error" role="alert">Change or remove unavailable items in your cart.</p>}
            {problem && <p className="by-error" role="alert">{problem} <a href="#account/orders">Check orders</a></p>}
            {review && !selected && !book.loading && <p className="by-muted">Select a delivery address to continue.</p>}
            {review ? <button className="btn" disabled={!canPlace} onClick={submit}>
              {submitting ? 'Placing order…' : 'Place demo order'} <ArrowRight size={17} /></button>
              : ready && !busy ? <a className="btn" href="#checkout">Continue to checkout <ArrowRight size={17} /></a>
                : <button className="btn" disabled>Continue to checkout</button>}
          </aside>
        </div>}
  </section>
}
