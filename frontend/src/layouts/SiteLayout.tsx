import { InboxLink } from '../features/agriculture/Inbox'
import { useState, type ReactNode } from 'react'
import { Heart, Menu, Search, ShoppingBasket, MapPin, ArrowUpRight, LayoutDashboard } from 'lucide-react'
import { Brand } from '../components/Brand'
import { Dialog } from '../components/Dialog'
import { AccountMenu } from '../features/auth/AccountMenu'
import { useAuth } from '../features/auth/AuthContext'
import { CartDrawer } from '../features/buyer/CartDrawer'
import { dashboard } from '../services/auth'
import { useShop } from '../hooks/useShop'

const pages = [['home', 'Home'], ['shop', 'Marketplace'], ['farmers', 'Our farmers'], ['seasons', 'In season']] as const

function SearchBar({ query }: {query:string}) {
  return <search className="site-search"><form onSubmit={e => {
    e.preventDefault()
    const query = String(new FormData(e.currentTarget).get('q') || '').trim()
    location.hash = query ? 'shop?q=' + encodeURIComponent(query) : 'shop'
  }}>
    <button type="submit" aria-label="Search"><Search size={19} /></button>
    <input key={query} type="search" name="q" maxLength={120} aria-label="Search for produce" placeholder="Search produce…" defaultValue={query} />
  </form></search>
}

function Header({route,query}: {route:string;query:string}) {
  const [mobile, setMobile] = useState(false)
  const { user } = useAuth()
  const { cart, wishlist, openCart } = useShop()
  const canShop = !user || user.role === 'CUSTOMER'
  const count = cart?.items.length ?? 0
  const page = route.split('/')[0]
  const active = page === 'product' || page === 'compare' ? 'shop' : page === 'farm' ? 'farmers' : page
  const navigation = <nav aria-label="Main">
    {pages.map(([hash, label]) =>
      <a href={'#' + hash} key={hash} onClick={() => setMobile(false)} aria-current={active === hash ? 'page' : undefined}>{label}</a>)}
    {canShop && <a className="mobile-dashboard" href="#account/wishlist" onClick={() => setMobile(false)}><Heart size={17} /> Wishlist</a>}
    {user && <a className="mobile-dashboard" onClick={() => setMobile(false)} href={'#' + dashboard(user.role)}>Dashboard</a>}
  </nav>
  return <header className="site-header">
    <div className="wrap site-bar">
      <button className="icon-button menu-trigger" aria-label="Open navigation" aria-expanded={mobile} onClick={() => setMobile(true)}><Menu size={23} /></button>
      <Brand />
      {navigation}
      {['shop','farmers','admin','farmer'].includes(page || '')
        ? <span className="market-region"><MapPin size={17} />Karnataka, India</span>
        : <SearchBar query={query} />}
      <div className="site-actions">
        <InboxLink route={route}/>
        <AccountMenu route={route} />
        {canShop ? <>
          <a className="icon-button site-wish" href="#account/wishlist" aria-label={`Wishlist, ${wishlist.length} saved`}>
            <Heart size={21} />{wishlist.length > 0 && <b>{wishlist.length}</b>}
          </a>
          <button className="site-cart" onClick={openCart}>
            <ShoppingBasket size={21} /><span className="cart-name">Cart</span>{' '}
            <b key={count}>{count}</b>{' '}
            <i className="sr-only">{count===1?'item':'items'}</i>
          </button>
        </> : <a className="site-cart" href={'#' + dashboard(user.role)} aria-label="Dashboard"><LayoutDashboard size={18} /><span>Dashboard</span></a>}
      </div>
    </div>
    {mobile && <Dialog title="AgriConnect" className="mobile-menu" onClose={() => setMobile(false)}>
      {navigation}
      {!user && <a className="btn" onClick={() => setMobile(false)} href="#login">Sign in</a>}
    </Dialog>}
  </header>
}

function Footer() {
  const [year] = useState(() => new Date().getFullYear())
  const { user } = useAuth()
  return <footer className="site-footer">
    <div className="wrap">
      <div className="footer-top">
        <div><Brand /><p>Good food begins with knowing who grew it.</p><span><MapPin size={15} />Karnataka, India</span></div>
        <div><strong>Discover</strong><a href="#shop">Marketplace</a><a href="#farmers">Our farmers</a><a href="#seasons">In season</a><a href="#about">How it works</a></div>
        <div><strong>Account</strong>{user ? <>
          <a href={'#' + dashboard(user.role)}>Dashboard</a><a href="#account/profile">Profile</a><a href="#account/security">Security</a>
        </> : <><a href="#login">Sign in</a><a href="#register">Create account</a><a href="#register/farmer">Sell your produce <ArrowUpRight size={14} /></a></>}</div>
      </div>
      <div className="footer-end">© {year} AgriConnect<span>Local marketplace · No online payments</span></div>
    </div>
  </footer>
}

export function SiteLayout({route,query,children}: {route:string;query:string;children: ReactNode}) {
  const { drawer, closeCart } = useShop()
  const simple = /^(farmer|admin|login|register|expired|denied)(\/|$)/.test(route)
  return <>
    <a className="skip" href="#content" onClick={e => { e.preventDefault(); document.getElementById('content')?.focus() }}>Skip to content</a>
    <Header key={route} route={route} query={query} />
    <main id="content" tabIndex={-1}>{children}</main>
    {!simple && <Footer />}
    {drawer && <CartDrawer onClose={closeCart} />}
  </>
}
