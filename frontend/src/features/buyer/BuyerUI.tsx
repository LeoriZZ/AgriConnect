import type { ReactNode } from 'react'
import { ArrowRight, Leaf, MapPin, Store, type LucideIcon } from 'lucide-react'
import type { Address, Farm } from '../../types/api'
import { useApi } from '../../hooks/useApi'

export function Empty({ icon: Icon, title, children, shop = false, onNavigate }: {
  icon: LucideIcon; title: string; children: ReactNode; shop?: boolean; onNavigate?: () => void
}) {
  return <div className="by-empty">
    <span className="by-symbol"><Icon size={27} strokeWidth={1.6} /></span>
    <h2>{title}</h2>
    <p>{children}</p>
    {shop && <a href="#shop" className="btn" onClick={onNavigate}>Shop produce <ArrowRight size={17} /></a>}
  </div>
}

export function Delivery({ address }: { address: Address['address'] }) {
  return <span className="by-address">
    <strong>{address.recipient}</strong>
    <span>{address.line1}</span>
    <span>{address.city}, {address.state} {address.pin}</span>
  </span>
}

export function FarmHeading({ slug, children, onNavigate }: {
  slug: string; children?: ReactNode; onNavigate?: (() => void) | undefined
}) {
  const { data } = useApi<Farm>(slug ? '/farmers/' + encodeURIComponent(slug) : null)
  return <div className="by-farm-heading">
    <span className="by-symbol"><Store size={19} /></span>
    <div>
      {data ? <a href={'#farm/' + data.slug} onClick={onNavigate}>{data.farmName}</a> : <strong>{slug ? 'Farm partner' : 'Other items'}</strong>}
      {data?.district && <small><MapPin size={13} /> {data.district}</small>}
    </div>
    {children}
  </div>
}

export function Note() {
  return <p className="by-note"><Leaf size={19} /><span>Each farm manages its own part of your order. Track progress by farm in your account.</span></p>
}
