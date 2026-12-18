import { useState } from 'react'
import { ArrowRight, ShoppingBag } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { api } from '../../services/api'
import { date, money, unit } from '../../utils/format'
import type { Page, Order, OrderStatus } from '../../types/api'
import { Badge, Empty, Head, label, Pager, SearchBox, useAction } from './ui'
import { useApi } from '../../hooks/useApi'
import { Failure, Skeleton } from '../../components/Feedback'
import { canCancel, next, statuses } from './actions'

const actions: Partial<Record<OrderStatus, string>> = {
  CONFIRMED: 'Confirm order', PREPARING: 'Start preparing', SHIPPED: 'Mark shipped', DELIVERED: 'Mark delivered',
}

function OrderDetails({ order, close, reload }: { order: Order; close: () => void; reload: () => void }) {
  const [cancel, setCancel] = useState(false)
  const { busy, run, feedback } = useAction()
  const stage = next[order.status]
  const cancellable = canCancel(order.status)
  function advance(status: OrderStatus) {
    run(() => api<Order>('/me/received-orders/' + order.id + '/status', 'PUT', { status }),
      'Order updated to ' + status.toLowerCase() + '.', () => { close(); reload() })
  }

  return <Dialog title="Order details" onClose={close} className="ws-modal">
    <div className="ws-stack">
      <div className="ws-row">
        <div><strong>{date(order.createdAt)}</strong><small>#{order.id}</small></div><Badge value={order.status} />
      </div>
      <div>
        {order.items.map(item => <div key={item.productId} className="ws-line">
          <div><strong>{item.name}</strong><small>{item.quantity} {unit(item.unit)} × {money(item.price)}</small></div>
          <strong>{money(item.subtotal)}</strong>
        </div>)}
      </div>
      <div className="ws-row"><strong>Active total</strong><strong>{money(order.activeTotal)}</strong></div>
      <p>This order view includes only items supplied by your farm.</p>
      {feedback}
      {cancel ? <>
        <p role="alert">Cancel all your items in this order and return their quantities to stock?</p>
        <div className="ws-actions">
          <button className="ws-btn" disabled={busy} onClick={() => setCancel(false)}>Keep order</button>
          <button className="ws-btn ws-danger" disabled={busy} onClick={() => advance('CANCELLED')}>Confirm cancellation</button>
        </div>
      </> : <div className="ws-actions">
        {cancellable && <button className="ws-btn" disabled={busy} onClick={() => setCancel(true)}>Cancel items</button>}
        {stage && <button className="ws-btn ws-primary" disabled={busy} onClick={() => advance(stage)}>
          {actions[stage]}<ArrowRight size={16} />
        </button>}
      </div>}
    </div>
  </Dialog>
}

export function OrderTable({ orders, reload }: { orders: Order[]; reload: () => void }) {
  const [selected, select] = useState<Order>()
  return <>
    <table aria-label="Received orders">
      <thead><tr><th>Order</th><th>Order date</th><th>Items</th><th>Original total</th><th>Status</th><th>Details</th></tr></thead>
      <tbody>{orders.map(order => <tr key={order.id}>
        <td><strong>#{order.id.slice(0, 8)}</strong></td>
        <td data-key="Order date">{date(order.createdAt)}</td>
        <td data-key="Items">{order.items.length}</td>
        <td data-key="Original total">{money(order.total)}</td>
        <td data-key="Status"><Badge value={order.status} /></td>
        <td><button className="ws-btn" onClick={() => select(order)}>View order</button></td>
      </tr>)}</tbody>
    </table>
    {selected && <OrderDetails order={selected} close={() => select(undefined)} reload={reload} />}
  </>
}

export function Orders() {
  const [from,setFrom] = useState('')
  const [until,setUntil] = useState('')
  const [filter, setFilter] = useState('')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const params=new URLSearchParams({q:query,status:filter,from,until,page:String(page)})
  const {data,error,loading,reload}=useApi<Page<Order>>('/me/received-orders/page?'+params)
  const rows=data?.items ?? []
  const filtered=!!(query || filter || from || until)
  return <>
    <Head title="Orders" sub="Review and fulfil the items supplied by your farm." />
    <section className="ws-card">
      <div className="ws-toolbar">
        <SearchBox placeholder="Search order ID or product" set={s => { setQuery(s); setPage(0) }} />
        <select aria-label="Order status" value={filter} onChange={e => { setFilter(e.target.value); setPage(0) }}>
          <option value="">All statuses</option>
          {statuses.map(s => <option key={s} value={s}>{label(s)}</option>)}
        </select>
      </div>
      <div className="ws-toolbar ws-actions">
        <label className="ws-date">From<input type="date" max={until} value={from} onChange={e=>{setPage(0);setFrom(e.target.value)}}/></label>
        <label className="ws-date">Through<input type="date" min={from} value={until} onChange={e=>{setPage(0);setUntil(e.target.value)}}/></label>
        {(from || until) && <button className="ws-link" onClick={()=>{setPage(0);setFrom('');setUntil('')}}>Clear dates</button>}
      </div>
      {from && until && from>until ? <p role="alert" className="ws-line">Choose an end date on or after the start date.</p> : error ? <Failure error={error} retry={reload}/> : loading ? <Skeleton/> : rows.length ? <OrderTable orders={rows} reload={reload} /> :
        <Empty icon={ShoppingBag} title={filtered ? 'No matching orders' : 'No orders yet'}>
          {filtered ? 'Try a different search or status.' : 'Orders for your products will appear here.'}
        </Empty>}
      <Pager page={page} total={data?.total ?? 0} size={10} set={setPage} />
    </section>
  </>
}
