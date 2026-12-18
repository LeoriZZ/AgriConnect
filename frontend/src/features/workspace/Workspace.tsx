import { Bulk,Promotions } from '../agriculture/Trade'
import { SeasonAdmin } from '../agriculture/Seasons'
import { Inbox } from '../agriculture/Inbox'
import { Bell,Ticket,CalendarDays } from 'lucide-react'
import { useState } from 'react'
import {
  ArrowUpRight, Boxes, ChartNoAxesCombined, ChevronDown, ClipboardCheck,
  LayoutDashboard, MessageSquare, Package, ShieldCheck, ShoppingBag, Sprout, Store, UserRound, Users,
  type LucideIcon,
} from 'lucide-react'
import { useAuth } from '../auth/AuthContext'
import { Admin } from './Admin'
import { Farmer } from './Farmer'
import './workspace.css'

type Link = [string, string, LucideIcon]
const sellerMenu: Link[] = [
  ['', 'Overview', LayoutDashboard], ['products', 'Products', Package],
  ['inventory', 'Inventory', Boxes], ['orders', 'Orders', ShoppingBag],
  ['bulk','Bulk requests',Boxes],['promotions','Promotions',Ticket],['notifications','Notifications',Bell],
  ['analytics', 'Analytics', ChartNoAxesCombined], ['storefront', 'Storefront', Store],
]
const adminMenu: Link[] = [
  ['', 'Overview', LayoutDashboard], ['users', 'Users', Users],
  ['farmers', 'Farmer reviews', ClipboardCheck], ['products', 'Moderation', ShieldCheck],
  ['seasons','Harvest calendar',CalendarDays],['promotions','Promotions',Ticket],['notifications','Notifications',Bell],
  ['reviews', 'Product reviews', MessageSquare],
]

export function Workspace({ route }: { route: string }) {
  const { user } = useAuth()
  const [open, setOpen] = useState(false)
  const admin = user?.role === 'ADMIN'
  const [root, section = ''] = route.split('/')
  const menu = admin ? adminMenu : sellerMenu
  const page = menu.find(([path]) => path === section)
  const RoleIcon = admin ? ShieldCheck : Sprout
  if (!user || user.role === 'CUSTOMER' || root !== (admin ? 'admin' : 'farmer')) return null

  return <div className="ws">
    <div className="ws-layout">
      <aside className="ws-side">
        <div className="ws-identity">
          <span className="ws-mark"><RoleIcon size={21} /></span>
          <div><strong>{admin ? 'Administration' : 'Farm workspace'}</strong><small>{user.fullName}</small></div>
          <button className="ws-mobile" aria-label={(page?.[1] || 'Workspace') + ' menu'} aria-expanded={open} aria-controls="ws-links"
            onClick={() => setOpen(!open)}>{page?.[1] || 'Menu'}<ChevronDown size={16} /></button>
        </div>
        <nav aria-label={admin ? 'Administration' : 'Farm'} id="ws-links" data-expanded={open}>
          {menu.map(([path, label, Icon]) =>
            <a key={path} href={'#' + root + (path ? '/' + path : '')}
              aria-current={section === path ? 'page' : undefined} onClick={() => setOpen(false)}>
              <Icon size={18} />{label}
            </a>)}
          <a className="ws-profile" href="#account/profile"><UserRound size={18} />My profile<ArrowUpRight size={15} /></a>
        </nav>
      </aside>
      <div className="ws-main" key={route}>
        {!page ? <a href={'#' + root}>Back to overview</a> :
          section==='notifications'?<Inbox/>:section==='seasons'?<SeasonAdmin/>:
          section==='bulk'?<Bulk seller/>:section==='promotions'?<Promotions admin={admin}/>:
          admin ? <Admin page={section} /> : <Farmer page={section} />}
      </div>
    </div>
  </div>
}
