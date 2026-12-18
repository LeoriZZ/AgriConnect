import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode } from 'react'
import { useAuth } from '../features/auth/AuthContext'
import { api } from '../services/api'
import type { Product, Cart } from '../types/api'
import { toast } from '../components/Feedback'

function useShopState() {
  const { user } = useAuth()
  const customer = user?.role === 'CUSTOMER'
  const [cart, setCart] = useState<Cart | null>(null)
  const [wishlist, setWishlist] = useState<{id:number}[]>([])
  const [loading, setLoading] = useState(customer)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [drawer, setDrawer] = useState(false)
  const writing = useRef(false)
  const version = useRef(0)

  const readCart = useCallback((signal?: AbortSignal) => {
    if (!customer) return
    const request = ++version.current
    return Promise.all([
      api<Cart>('/me/cart', 'GET', undefined, signal),
      api<number[]>('/me/wishlist/ids', 'GET', undefined, signal),
    ]).then(([basket, saved]) => {
      if (request !== version.current || signal?.aborted) return
      setError('')
      setCart(basket)
      setWishlist(saved.map(id=>({id})))
    }).catch(e => {
      if (request === version.current && !signal?.aborted) setError(e instanceof Error ? e.message : 'Please try again.')
    }).finally(() => {
      if (request === version.current && !signal?.aborted) setLoading(false)
    })
  }, [customer])
  const refresh = useCallback(async () => {
    if (!customer) return
    setLoading(true)
    await readCart()
  }, [customer, readCart])
  useEffect(() => {
    const controller = new AbortController()
    void readCart(controller.signal)
    // Reconcile changes made in another tab when this one regains focus.
    const sync = () => { if (!writing.current) void readCart(controller.signal) }
    window.addEventListener('focus', sync)
    const close = () => setDrawer(false)
    window.addEventListener('hashchange', close)
    return () => {
      controller.abort()
      window.removeEventListener('focus', sync)
      window.removeEventListener('hashchange', close)
    }
  }, [readCart])
  function requireBuyer() {
    if (!user) location.hash = 'login?next=' + encodeURIComponent(location.hash.slice(1) || 'shop')
    else if (!customer) toast('Use a customer account to shop.', 'error')
    return customer
  }
  async function change(commit: () => Promise<void>) {
    if (!requireBuyer() || writing.current) return
    writing.current = true
    ++version.current
    setBusy(true)
    setLoading(false)
    try {
      await commit()
      setError('')
    } catch (e) {
      toast(e instanceof Error ? e.message : 'Please try again.', 'error')
      await refresh()
    } finally { writing.current = false; setBusy(false) }
  }
  const add = (product: Product, quantity = 1) => change(async () => {
    setCart(await api<Cart>('/me/cart/' + product.id, 'POST', { quantity }))
    setDrawer(true)
  })
  const toggle = (product: Product) => change(async () => {
    const saved = wishlist.some(p => p.id === product.id)
    await api<void>('/me/wishlist/' + product.id, saved ? 'DELETE' : 'PUT')
    setWishlist(previous => saved ? previous.filter(p => p.id !== product.id) : [...previous, product])
    toast(saved ? 'Removed from wishlist' : 'Saved to wishlist')
  })
  const setQuantity = (id: number, quantity: number) => change(async () => {
    setCart(await api<Cart>('/me/cart/' + id, 'PUT', { quantity }))
  })
  const discard = (suffix: string) => change(async () => {
    await api<void>('/me/cart' + suffix, 'DELETE')
    setCart(await api<Cart>('/me/cart'))
  })
  return {
    cart, wishlist, loading, busy, error, refresh, add, toggle, setQuantity,
    remove: (id: number) => discard('/' + id), clear: () => discard(''), drawer,
    openCart: () => customer ? setDrawer(true) : (location.hash = user ? 'denied' : 'login?next=cart'),
    closeCart: () => setDrawer(false),
  }
}

const ShopContext = createContext<ReturnType<typeof useShopState> | null>(null)

// The provider is keyed by account ID. No cart or saved products survive an account switch.
export function ShopProvider({ children }: { children: ReactNode }) {
  const shop = useShopState()
  return <ShopContext.Provider value={shop}>{children}</ShopContext.Provider>
}

export function useShop() {
  const shop = useContext(ShopContext)
  if (!shop) throw new Error('ShopProvider is missing.')
  return shop
}
