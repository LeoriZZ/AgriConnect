import { Bulk } from '../agriculture/Trade'
import { Discover } from '../agriculture/Discover'
import { Inbox } from '../agriculture/Inbox'
import { Bell,Boxes,Tractor } from 'lucide-react'
import { useState } from 'react'
import {
  ArrowRight, ArrowUpRight, ChevronDown, Heart, LayoutGrid, LockKeyhole, MapPin, Package,
  ShoppingBasket, UserRound,
} from 'lucide-react'
import { Failure, Skeleton } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import { useShop } from '../../hooks/useShop'
import { Paging } from '../../components/Paging'
import type { Address, Order, Page, Product } from '../../types/api'
import { AccountSettings } from '../auth/AccountSettings'
import { useAuth } from '../auth/AuthContext'
import { ProductCard } from '../catalog/ProductCard'
import { Addresses } from './Addresses'
import { Delivery, Empty } from './BuyerUI'
import { Checkout } from './Checkout'
import { History, OrderDetails, OrderList } from './Orders'
import { addresses, orders } from './purchases'
import './buyer.css'

const links = [
  { path: 'account', name: 'Overview', Icon: LayoutGrid },
  { path: 'account/orders', name: 'Orders', Icon: Package },
  { path: 'account/wishlist', name: 'Wishlist', Icon: Heart },
  { path: 'account/farms', name: 'Favourite farms', Icon: Tractor },
  { path: 'account/bulk', name: 'Bulk requests', Icon: Boxes },
  { path: 'account/notifications', name: 'Notifications', Icon: Bell },
  { path: 'account/addresses', name: 'Addresses', Icon: MapPin },
  { path: 'account/profile', name: 'Personal profile', Icon: UserRound },
  { path: 'account/security', name: 'Security', Icon: LockKeyhole },
]

function AccountNav({ route }: { route: string }) {
  const [open, setOpen] = useState(false)
  const { user } = useAuth()
  const active = links.find(link => link.path === route) ?? links[0]!
  return <aside className="by-sidebar">
    <div className="by-me">
      <span className="by-symbol">{user?.fullName.slice(0, 1).toUpperCase()}</span>
      <div><strong>{user?.fullName}</strong><small>Customer account</small></div>
    </div>
    <button aria-controls="by-pages" aria-expanded={open} onClick={() => setOpen(!open)}>
      <active.Icon size={18} /> {active.name} <ChevronDown size={18} />
    </button>
    <nav id="by-pages" aria-label="Customer account" className={open ? 'is-open' : ''}>
      {links.map(({ path, name, Icon }) => <a key={path} href={'#' + path}
        aria-current={route === path ? 'page' : undefined} onClick={() => setOpen(false)}>
        <Icon size={19} />{name}</a>)}
    </nav>
  </aside>
}

function Wishlist() {
  const { loading, error, wishlist, refresh } = useShop()
  const [requested,select]=useState(0)
  const page=Math.min(requested,Math.max(0,Math.ceil(wishlist.length/12)-1))
  const saved=useApi<Page<Product>>(wishlist.length ? '/me/wishlist/page?page='+page+'&count='+wishlist.length : null)
  if(saved.error) return <Failure error={saved.error} retry={saved.reload} />
  if(saved.loading) return <Skeleton count={3}/>
  if (error) return <Failure error={error} retry={refresh} />
  if (loading) return <Skeleton count={3} />
  if (!wishlist.length) return <div className="by-panel">
    <Empty icon={Heart} title="Save your favourites" shop>
      Tap the heart on any product to keep it on your wishlist.
    </Empty>
  </div>
  return <><div className="by-saved">{saved.data?.items.map(product => <ProductCard key={product.id} product={product} />)}</div><Paging page={page} total={saved.data?.total ?? 0} size={12} set={select}/></>
}

function Overview() {
  const { user } = useAuth()
  const history = useApi<Page<Order>>(orders+'/page')
  const book = useApi<Address[]>(addresses)
  const { loading, error, cart, wishlist, refresh } = useShop()
  const primary = book.data?.find(item => item.primary)
  const stats = [
    { name: 'Orders', href: '#account/orders', value: history.data?.total, Icon: Package },
    { name: 'Wishlist', href: '#account/wishlist', value: !loading && !error ? wishlist.length : undefined, Icon: Heart },
    { name: 'Cart items', href: '#cart', value: !loading && !error ? cart?.items.length : undefined, Icon: ShoppingBasket },
  ]

  return <div className="by-stack">
    <div className="by-greeting">
      <svg viewBox="0 0 560 190" aria-hidden="true" preserveAspectRatio="none">
        <circle cx="428" cy="61" r="29" fill="#ffd278" stroke="none" />
        {Array.from({ length: 15 }, (_, i) =>
          <path key={i} d={'M0 ' + (162 + i * 8) + ' Q116 ' + (45 + 8 * i) + ' 320 ' + (122 + i * 9)
            + ' Q400 ' + (144 + 10 * i) + ' 560 ' + (57 + 10 * i)} />)}
      </svg>
      <p>Account overview</p>
      <h1>Welcome, <em>{user?.fullName.split(' ')[0]}.</em></h1>
      <a href="#shop">Explore the market <ArrowRight size={17} /></a>
    </div>
    <div className="by-stats">
      {stats.map(({ name, href, value, Icon }) => <a href={href} key={name}>
        <span className="by-symbol"><Icon size={20} /></span>
        <span><strong>{value ?? '–'}</strong>{name}</span><ArrowUpRight size={17} />
      </a>)}
    </div>
    {error && <Failure error={error} retry={refresh} />}
    <section className="by-panel">
      <div className="by-bar">
        <h2 className="by-subhead">Recent orders</h2>
        <a className="by-link" href="#account/orders">All orders <ArrowRight size={15} /></a>
      </div>
      {history.error ? <Failure error={history.error} retry={history.reload} /> :
        !history.data ? <Skeleton /> : <OrderList entries={history.data.items.slice(0, 3)} />}
    </section>
    <section className="by-panel">
      <div className="by-bar">
        <h2 className="by-subhead">Primary address</h2>
        <a className="by-link" href="#account/addresses">Manage <ArrowRight size={15} /></a>
      </div>
      {book.error ? <Failure error={book.error} retry={book.reload} /> :
        book.loading ? <Skeleton /> : primary ? <Delivery address={primary.address} /> :
          <p className="by-muted">Add a delivery address for a quicker checkout.</p>}
    </section>
  </div>
}

function Account({ route }: { route: string }) {
  const detail = route.startsWith('account/orders/')
  const active = detail ? 'account/orders' : route
  const title = detail ? 'Order details' : links.find(item => item.path === active)?.name
  const settings = route === 'account/profile' || route === 'account/security'
  return <div className="by-account">
    <AccountNav route={active} />
    <div className="by-main">
      {route !== 'account' && !settings && title && <h1>{title}</h1>}
      {route === 'account' ? <Overview /> : route === 'account/orders' ? <History />
        : detail ? <OrderDetails id={route.slice('account/orders/'.length)} />
        : route === 'account/addresses' ? <Addresses />
        : route === 'account/wishlist' ? <Wishlist />
        : route==='account/farms'?<Discover saved/>:route==='account/bulk'?<Bulk/>:route==='account/notifications'?<Inbox buyer/>
        : settings ? <AccountSettings security={route === 'account/security'} />
        : <a className="by-link" href="#account">Return to your account</a>}
    </div>
  </div>
}

export function Buyer({ route }: { route: string }) {
  return <div className="by-area">
    <div className="wrap">
      {route === 'cart' || route === 'checkout' ? <Checkout key={route} review={route === 'checkout'} />
        : route.startsWith('confirmation/') ? <div className="by-centered">
          <OrderDetails id={route.slice('confirmation/'.length)} confirmation />
        </div> : <Account route={route} />}
    </div>
  </div>
}
