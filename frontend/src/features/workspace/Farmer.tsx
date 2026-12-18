import { ArrowUpRight, Boxes, IndianRupee, Package, ShoppingBag } from 'lucide-react'
import { useApi } from '../../hooks/useApi'
import { Failure, Skeleton } from '../../components/Feedback'
import type { Summary } from './reports'
import type { Order, Page } from '../../types/api'
import { money } from '../../utils/format'
import type { Farm, Inventory, Sales } from './types'
import { CardTitle, Empty, Head, Metric } from './ui'
import { lazy, Suspense } from 'react'
import { Orders, OrderTable } from './Orders'
import { Listings } from './Listings'
import { FarmStatus, Storefront } from './Storefront'

const Analytics = lazy(() => import('./Analytics').then(m => ({default:m.Analytics})))
const SalesChart = lazy(() => import('./Analytics').then(m => ({default:m.SalesChart})))

function Availability({ stock }: { stock: Inventory }) {
  const stocked = stock.inStock - stock.lowStock
  const end = (n: number) => 100 * n / Math.max(stock.listings, 1) + '%'
  const ring = 'conic-gradient(#123f31 0 ' + end(stocked) + ', #b6e861 0 ' + end(stock.inStock) + ', #e6ad5d 0)'
  return <section className="ws-card">
    <CardTitle title="Stock levels" link="#farmer/inventory" />
    {!stock.listings ? <Empty icon={Boxes} title="No inventory yet">
      Start by <a href="#farmer/products" className="ws-link">adding a product</a>.
    </Empty> : <div className="ws-stock">
      <div className="ws-ring" style={{ background: ring }}>
        <div><strong>{stock.listings}</strong><small>Products</small></div>
      </div>
      <div className="ws-legend">
        <span>Above threshold <b>{stocked}</b></span>
        <span>Low stock <b>{stock.lowStock}</b></span>
        <span>Out of stock <b>{stock.outOfStock}</b></span>
      </div>
    </div>}
  </section>
}

function Overview({ summary, farm, sales, orders, reload }: { summary:Summary; farm: Farm; sales: Sales; orders: Order[]; reload: () => void }) {
  const approved = farm.verification === 'APPROVED'
  const inventory = useApi<Inventory>('/me/inventory')
  const stock = inventory.data
  if (inventory.error) return <Failure error={inventory.error}
    retry={inventory.reload} />
  if (!stock) return <Skeleton />
  return <>
    <Head title="Farm overview" sub={farm.farmName + ' · All-time performance'}>
      <a className="ws-btn ws-primary" href={approved ? '#farm/' + farm.slug : '#farmer/storefront'}>
        {approved ? 'View storefront' : 'Storefront settings'}<ArrowUpRight size={16} />
      </a>
    </Head>
    {!approved && <FarmStatus farm={farm} compact />}
    <div className="ws-metrics">
      <Metric icon={IndianRupee} label="Revenue" value={money(sales.revenue)} sub={sales.deliveredOrders + (sales.deliveredOrders === 1 ? ' order delivered' : ' orders delivered')} accent />
      <Metric icon={ShoppingBag} label="Orders received" value={summary.orders} sub={summary.pending + ' pending'} />
      <Metric icon={Package} label="Products" value={stock.listings} sub={stock.active + (stock.active === 1 ? ' active listing' : ' active listings')} />
      <Metric icon={Boxes} label="Low stock" value={stock.lowStock} sub={stock.outOfStock + ' out of stock'} />
    </div>
    <div className="ws-split"><Suspense fallback={<Skeleton count={3} />}><SalesChart orders={summary} /></Suspense><Availability stock={stock} /></div>
    <section className="ws-card">
      <CardTitle title="Recent orders" link="#farmer/orders" />
      {orders.length ? <OrderTable orders={orders.slice(0, 5)} reload={reload} /> :
        <Empty icon={ShoppingBag} title="No orders yet">Your most recent orders will appear here.</Empty>}
    </section>
  </>
}

function Performance({ page, farm }: { page: string; farm: Farm }) {
  const orders = useApi<Page<Order>>(page==='analytics'?null:'/me/received-orders/page')
  const summary = useApi<Summary>('/me/received-orders/analytics')
  const sales = useApi<Sales>('/me/sales')
  function reload() { orders.reload(); sales.reload(); summary.reload() }
  const error=orders.error || sales.error || summary.error
  if(error) return <Failure error={error} retry={reload} />
  if(!summary.data || !sales.data || orders.loading) return <Skeleton />
  return page === 'analytics' ? <Suspense fallback={<Skeleton count={4} />}><Analytics sales={sales.data} orders={summary.data} /></Suspense> :
    <Overview summary={summary.data} sales={sales.data} orders={orders.data?.items ?? []} farm={farm} reload={reload} />
}

export function Farmer({ page }: { page: string }) {
  const { data: farm, error, reload } = useApi<Farm>('/me/farm')
  if (error) return <Failure error={error} retry={reload} />
  if (!farm) return <Skeleton />
  if (page === 'orders') return <Orders />
  if (page === 'storefront') return <Storefront farm={farm} reload={reload} />
  if (page === 'products' || page === 'inventory') return <Listings inventory={page === 'inventory'} farm={farm} />
  return <Performance page={page} farm={farm} />
}
