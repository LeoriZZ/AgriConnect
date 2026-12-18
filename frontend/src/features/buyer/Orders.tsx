import { useState } from 'react'
import { ArrowLeft, ArrowRight, Check, ChevronRight, MapPin, Package, PackageCheck } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton, toast } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import { useShop } from '../../hooks/useShop'
import { Paging } from '../../components/Paging'
import type { Page, Order, OrderStatus } from '../../types/api'
import { date, money, unit } from '../../utils/format'
import { Delivery, Empty, FarmHeading } from './BuyerUI'
import { cancelOrder, failureMessage, orders } from './purchases'
import { groupByFarm, showCancellation, validOrderId } from './presentation'

const stages: OrderStatus[] = ['PENDING', 'CONFIRMED', 'PREPARING', 'SHIPPED', 'DELIVERED']
const labels: Record<OrderStatus, string> = {
  PENDING: 'Pending', CONFIRMED: 'Confirmed', PREPARING: 'Preparing', SHIPPED: 'Shipped',
  DELIVERED: 'Delivered', CANCELLED: 'Cancelled',
}

function Status({ value }: { value: OrderStatus }) {
  return <span className={'by-tag by-' + value.toLowerCase()}>{labels[value]}</span>
}

function Timeline({ value }: { value: OrderStatus }) {
  if (value === 'CANCELLED') return null
  const current = stages.indexOf(value)
  return <ol className="by-timeline" aria-label="Farm order progress">
    {stages.map((stage, i) => <li key={stage} className={i <= current ? 'is-done' : ''}
      aria-current={i === current ? 'step' : undefined}>
      <span>{i <= current && <Check size={13} strokeWidth={3} />}</span>
      {labels[stage]}
    </li>)}
  </ol>
}

export function OrderList({ entries }: { entries: Order[] }) {
  if (!entries.length) return <Empty icon={Package} title="Your first harvest awaits" shop>
    When you place an order, you’ll see its details and delivery progress here.
  </Empty>
  return <div className="by-order-list">
    {entries.map(order => <a key={order.id} href={'#account/orders/' + order.id}>
      <span className="by-symbol"><Package size={20} /></span>
      <span className="by-order-name"><strong>Order #{order.id.slice(0, 8).toUpperCase()}</strong>
        <small>{date(order.createdAt)} · {order.items.length} {order.items.length === 1 ? 'item' : 'items'}</small>
      </span>
      <Status value={order.status} />
      <strong>{money(order.activeTotal)}</strong>
      <ChevronRight size={18} />
    </a>)}
  </div>
}

export function History() {
  const [page,setPage]=useState(0)
  const { data, error, reload } = useApi<Page<Order>>(orders+'/page?page='+page)
  return <div className="by-panel">
    {error ? <Failure error={error} retry={reload} /> : !data ? <Skeleton /> : <><OrderList entries={data.items} /><Paging page={page} total={data.total} size={data.size} set={setPage}/></>}
  </div>
}

function Cancel({ order, onCancelled }: { order: Order; onCancelled: () => void }) {
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const { refresh } = useShop()
  if (!showCancellation(order.items)) return null

  async function confirm() {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      await cancelOrder(order.id)
      setOpen(false)
      toast('Order cancelled.')
      onCancelled()
      void refresh()
    } catch (reason) {
      setError(failureMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  return <>
    <button className="by-link by-red" onClick={() => setOpen(true)}>Cancel order</button>
    {open && <Dialog title="Cancel this order?" onClose={() => { if (!busy) { setOpen(false); onCancelled() } }}>
      <div className="by-confirm">
        <p>All remaining items from every farm in this order will be cancelled. This can’t be undone.</p>
        {error && <p role="alert" className="by-error">{error}</p>}
        <button className="btn by-danger" onClick={confirm} disabled={busy}>
          {busy ? 'Cancelling…' : 'Yes, cancel order'}
        </button>
        <button className="btn secondary" onClick={() => { setOpen(false); if (error) onCancelled() }} disabled={busy}>
          Keep order
        </button>
      </div>
    </Dialog>}
  </>
}

export function OrderDetails({ id, confirmation = false }: { id: string; confirmation?: boolean }) {
  const valid = validOrderId(id)
  const { data: order, error, reload } = useApi<Order>(valid ? orders + '/' + id : null)
  if (!valid || error) return <div className="by-panel">
    <a className="by-link" href="#account/orders"><ArrowLeft size={16} /> Order history</a>
    {error ? <Failure error={error} retry={reload} /> : <p role="alert">Invalid order number.</p>}
  </div>
  if (!order) return <Skeleton />

  return <div className="by-stack">
    {confirmation ? <div className="by-success">
      <span className="by-symbol"><PackageCheck size={30} /></span>
      <h1>{order.status === 'CANCELLED' ? 'Order cancelled' : 'Your order is in.'}</h1>
      <p>Demonstration order · No payment was taken.</p>
      <a className="btn" href={'#account/orders/' + order.id}>View order <ArrowRight size={16} /></a>
    </div> : <div className="by-bar">
      <a className="by-link" href="#account/orders"><ArrowLeft size={16} /> Order history</a>
      <button className="by-link" onClick={reload}>Refresh status</button>
    </div>}
    <article className="by-panel">
      <div className="by-bar">
        <h2 className="by-subhead">Order #{order.id.slice(0, 8).toUpperCase()}</h2>
        <Status value={order.status} />
      </div>
      <p className="by-muted">{date(order.createdAt)} · {order.id}</p>
      {groupByFarm(order.items).map(([slug, items]) => <section className="by-portion" key={slug}>
        <FarmHeading slug={slug}><Status value={items[0]!.status} /></FarmHeading>
        <Timeline value={items[0]!.status} />
        {items.map(item => <div key={item.productId} className="by-bar by-receipt">
          <span>{item.name}{item.status === 'DELIVERED' && <small><a className="by-link" href={'#product/' + item.productId}>Review product</a></small>}<small>{item.quantity} {unit(item.unit)} × {money(item.price)}</small></span>
          <strong>{money(item.subtotal)}</strong>
        </div>)}
      </section>)}
      {order.coupon && <p className="field-offer">Savings included · {order.coupon} · {money(order.discount)}</p>}
      {order.activeTotal !== order.total && <div className="by-bar by-muted">
        <span>Original total</span><s>{money(order.total)}</s></div>}
      <div className="by-bar by-amount"><span>Order total</span><strong>{money(order.activeTotal)}</strong></div>
      {order.delivery && <div className="by-destination">
        <span className="by-symbol"><MapPin size={18} /></span>
        <div><h3>Delivery address</h3><Delivery address={order.delivery} /></div>
      </div>}
    </article>
    <div className="by-bar">
      <a className="by-link" href="#shop">Continue shopping <ArrowRight size={16} /></a>
      {!confirmation && <Cancel order={order} onCancelled={reload} />}
    </div>
  </div>
}
