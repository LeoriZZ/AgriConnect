import { useState } from 'react'
import {
  BarChart, Bar, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts'
import { ChartNoAxesCombined, IndianRupee, Package, ShoppingBag } from 'lucide-react'
import { money } from '../../utils/format'
import type { Sales } from './types'
import { CardTitle, Empty, Head, Metric } from './ui'
import { trend, type Summary } from './reports'

const axis = new Intl.NumberFormat('en-IN', {notation:'compact'})

export function SalesChart({ orders, revenue = false }: { orders: Summary; revenue?: boolean }) {
  const [daily, setDaily] = useState(!revenue)
  const rows = trend(orders, daily)
  const delivered = rows.reduce((sum,r)=>sum+r.Delivered,0)
  const active = rows.some(r => revenue ? r.Delivered : r.Delivered + r.Open + r.Cancelled)
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const title = revenue ? 'Delivered revenue' : 'Order activity'
  return <section className="ws-card">
    <CardTitle title={title}>
      <select className="ws-period" aria-label={title + ' period'}
        value={daily ? 'week' : 'months'} onChange={e => setDaily(e.target.value === 'week')}>
        <option value="week">Last 7 days</option>
        <option value="months">Last 6 months</option>
      </select>
    </CardTitle>
    {revenue && active && <div className="ws-sales-breakdown">
      <strong>{money(rows.reduce((sum,r)=>sum+r.Revenue,0))}</strong>
      <span>from {delivered} delivered {delivered===1?'order':'orders'} in this period</span>
    </div>}
    <p className="ws-line">Deliveries use the recorded delivery date. Open and cancelled orders use placement dates. Undated deliveries appear in lifetime totals only.</p>
    {!active ? <Empty icon={ChartNoAxesCombined} title={revenue ? 'No delivered sales in this period' : 'No orders in this period'}>
      {orders.orders ? 'Try another date range.' : 'This chart will fill in as customers order your products.'}
    </Empty> : <>
      <div className="ws-legend">
        {revenue ? <span>By delivery date · INR</span> :
          <><span>Delivered</span><span>Open</span><span>Cancelled</span></>}
      </div>
      <figure className="ws-chart" aria-label={title + (daily ? " · last seven days" : " · last six months")}>
        <ResponsiveContainer width="100%" height="100%" minWidth={0} initialDimension={{ width: 360, height: 218 }}>
          <BarChart data={rows} margin={{ left: 0, right: 4, top: 10, bottom: 0 }} accessibilityLayer>
            <CartesianGrid stroke="#e4e9e4" strokeDasharray="3 3" vertical={false} />
            <XAxis dataKey="period" axisLine={false} tickLine={false} tick={{ fill: '#516358', fontSize: 12 }} />
            <YAxis width={revenue ? 54 : 30} axisLine={false} tickLine={false} allowDecimals={revenue}
              tick={{ fill: '#516358', fontSize: 11 }}
              tickFormatter={value => axis.format(value)} />
            <Tooltip itemStyle={{ color: '#103e2c' }} cursor={{ fill: '#f5f8f0' }} contentStyle={{ border: 'none', borderRadius: 12, boxShadow: '0 5px 24px #0d321f22' }}
              formatter={value => revenue ? money(Number(value)) : String(value)} />
            {revenue ? <Bar dataKey="Revenue" fill="#268451" radius={[6,6,0,0]} maxBarSize={56} isAnimationActive={!reduced} animationDuration={350} /> :
              <>
                <Bar dataKey="Delivered" stackId="orders" fill="#123f31" maxBarSize={54} isAnimationActive={false} />
                <Bar dataKey="Open" stackId="orders" fill="#b6e861" maxBarSize={54} isAnimationActive={false} />
                <Bar dataKey="Cancelled" stackId="orders" fill="#e6ad5d" maxBarSize={54} isAnimationActive={false} />
              </>}
          </BarChart>
        </ResponsiveContainer>
      </figure>
      <div className="sr-only">
        {rows.map(r => <p key={r.id}>{r.period} · {revenue ? money(r.Revenue) :
          r.Delivered + ' delivered, ' + r.Open + ' open, ' + r.Cancelled + ' cancelled'}</p>)}
      </div>
    </>}
  </section>
}

export function Analytics({ sales, orders }: { sales: Sales; orders: Summary }) {
  const products = orders.top
  return <>
    <Head title="Analytics" sub="Lifetime totals for items delivered by your farm." />
    <div className="ws-metrics ws-three">
      <Metric icon={IndianRupee} value={money(sales.revenue)} label="Revenue" sub="Delivered sales" accent />
      <Metric icon={ShoppingBag} value={sales.deliveredOrders} label="Delivered orders" sub="Distinct orders" />
      <Metric icon={Package} value={sales.deliveredLines} label="Items sold" sub="Delivered order lines" />
    </div>
    <div className="ws-split">
      <SalesChart orders={orders} revenue />
      <section className="ws-card">
        <CardTitle title="Top products by revenue" />
        {products.length ? products.map((p, i) => <div key={p.id} className="ws-line">
          <span className="ws-rank">{i + 1}</span>
          <div><strong>{p.name}</strong><small>{p.lines} {p.lines === 1 ? 'order' : 'orders'}</small></div>
          <strong>{money(p.amount)}</strong>
        </div>) : <Empty icon={Package} title="No delivered products yet">A ranking appears after your first delivery.</Empty>}
      </section>
    </div>
    <SalesChart orders={orders} />
  </>
}
