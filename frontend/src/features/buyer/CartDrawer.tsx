import { ArrowRight, ShoppingBasket } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton, Toasts } from '../../components/Feedback'
import { useShop } from '../../hooks/useShop'
import { money } from '../../utils/format'
import { Empty } from './BuyerUI'
import { CartItems } from './CartItems'
import './buyer.css'

export function CartDrawer({ onClose }: { onClose: () => void }) {
  const { cart, busy, loading, error, refresh } = useShop()
  const ready = cart?.items.every(item => item.purchasable)
  return <Dialog className="by-drawer" title="Your cart" onClose={onClose}>
    <Toasts />
    <div className="by-drawer-body">
      {error ? <Failure error={error} retry={refresh} />
        : loading || !cart ? <Skeleton /> : !cart.items.length ?
          <Empty icon={ShoppingBasket} title="Your cart is empty" shop onNavigate={onClose}>Add some produce to get started.</Empty> :
          <>
            <div className="by-scroll"><CartItems items={cart.items} onNavigate={onClose} /></div>
            <div className="by-drawer-total">
              {!ready && <p className="by-error">Change or remove unavailable items to continue.</p>}
              <div className="by-bar by-amount"><span>Order total</span><strong>{money(cart.total)}</strong></div>
              <a className="btn secondary" href="#cart" onClick={onClose}>View cart</a>
              {ready && !busy ? <a className="btn" href="#checkout" onClick={onClose}>Checkout <ArrowRight size={16} /></a>
                : <button type="button" className="btn" disabled>Checkout</button>}
            </div>
          </>}
    </div>
  </Dialog>
}
