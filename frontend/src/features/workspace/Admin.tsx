import { useState, type FormEvent } from 'react'
import { ArrowUpRight, ClipboardCheck, Package, MessageSquare, ShieldCheck, ShoppingBag, Users } from 'lucide-react'
import { useApi } from '../../hooks/useApi'
import { api } from '../../services/api'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton } from '../../components/Feedback'
import type { Comment } from '../catalog/Reviews'
import type { Account } from '../../services/auth'
import type { Page, Product } from '../../types/api'
import { date, money, unit } from '../../utils/format'
import type { Farm, Metrics } from './types'
import { Badge, CardTitle, Empty, Head, label, Metric, Pager, ProductCell, SearchBox, useAction } from './ui'

type Action = {
  title: string; detail: string; path: string; change: Record<string, string | boolean>; danger?: boolean
}

function Decision({ action, close, reload }: { action: Action; close: () => void; reload: () => void }) {
  const { busy, feedback, run } = useAction()
  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const reason = String(new FormData(e.currentTarget).get('reason')).trim()
    run(() => api(action.path, 'PUT', { ...action.change, reason }), 'Decision recorded.', () => {
      close()
      reload()
    })
  }
  return <Dialog title={action.title} onClose={close} className="ws-modal">
    <form className="ws-form" onSubmit={submit}>
      <p>{action.detail}</p>
      <label>Reason for this decision<textarea name="reason" maxLength={500} required rows={4} /></label>
      <small>Saved in the audit log. Growers can see verification feedback.</small>
      {feedback}
      <div className="ws-actions"><button className="ws-btn" type="button" onClick={close}>Cancel</button>
        <button disabled={busy} className={'ws-btn ' + (action.danger ? 'ws-danger' : 'ws-primary')}>{action.title}</button>
      </div>
    </form>
  </Dialog>
}

const links = [
  ['users', 'User accounts', 'Search by name or email and manage access.', Users],
  ['farmers', 'Farm applications', 'Review profiles and share feedback.', ClipboardCheck],
  ['reviews', 'Product reviews', 'Moderate verified customer feedback.', MessageSquare],
  ['products', 'Product moderation', 'Inspect and manage public listings.', ShieldCheck],
] as const

function Overview() {
  const metrics = useApi<Metrics>('/admin/metrics')
  const queue = useApi<Page<Farm>>('/admin/farmers?status=PENDING&size=5')
  const data = metrics.data
  if (metrics.error) return <Failure error={metrics.error} retry={metrics.reload} />
  if (!data) return <Skeleton />
  return <>
    <Head title="Marketplace overview" sub="Account access, seller applications and catalogue activity." />
    <div className="ws-metrics">
      <Metric icon={ClipboardCheck} value={data.pendingFarms} label="Pending farms" sub="Awaiting approval" accent />
      <Metric icon={Users} value={data.accounts} label="Accounts" sub="All registered roles" />
      <Metric icon={Package} value={data.listings} label="Products" sub="Includes drafts" />
      <Metric icon={ShoppingBag} value={data.orders} label="Orders" sub="All statuses" />
    </div>
    <section className="ws-card ws-activity" aria-label="Marketplace activity">
      <div><small>Delivered merchandise</small><strong>{money(data.deliveredValue)}</strong></div>
      <div><small>Bulk agreements</small><strong>{data.agreements}</strong></div>
      <a href="#admin/promotions"><small>Codes redeemed</small><strong>{data.redemptions}<ArrowUpRight size={16}/></strong></a>
      <a href="#admin/seasons"><small>Seasonal crops</small><strong>{data.seasonalCrops}<ArrowUpRight size={16}/></strong></a>
      <a href="#admin/reviews"><small>Published reviews</small><strong>{data.publishedReviews}<ArrowUpRight size={16}/></strong></a>
      <a href="#admin/products?hidden=true"><small>Hidden listings</small><strong>{data.hiddenListings}<ArrowUpRight size={16}/></strong></a>
    </section>
    <div className="ws-split">
      <section className="ws-card">
        <CardTitle title="Verification queue" link="#admin/farmers" />
        {queue.error ? <Failure error={queue.error} retry={queue.reload} /> : !queue.data ? <Skeleton /> :
          queue.data.items.length ? queue.data.items.map(farm => <div key={farm.userId}>
            <div className="ws-line">
              <div><strong>{farm.farmName}</strong>
                <small>{[farm.farmerName, farm.district, farm.state].filter(Boolean).join(' · ')}</small>
              </div>
              <Badge value={farm.description ? farm.verification : 'INCOMPLETE'} />
            </div>
            {queue.data?.items.length === 1 && <div className="ws-application-detail">
              <p>{farm.description || 'The farmer has yet to submit their storefront details.'}</p>
              {farm.specialties && <strong>{farm.specialties}</strong>}
              <a className="ws-btn" href="#admin/farmers">Review application <ArrowUpRight size={16} /></a>
            </div>}
          </div>) : <Empty title="Reviews up to date" icon={ClipboardCheck}>New farm applications appear here.</Empty>}
      </section>
      <section className="ws-card">
        <CardTitle title="Quick access" />
        {links.map(([path, name, info, Icon]) => <a className="ws-line ws-shortcut" href={'#admin/' + path} key={path}>
          <Icon size={18} /><div><strong>{name}</strong><small>{info}</small></div><ArrowUpRight size={17} />
        </a>)}
      </section>
    </div>
  </>
}

const size = 10
function UserManagement() {
  const [action, setAction] = useState<Action>()
  const [page, setPage] = useState(0)
  const [filters, set] = useState({ q: '', role: '', status: '' })
  function filter(field: keyof typeof filters, value: string) {
    set({ ...filters, [field]: value })
    setPage(0)
  }
  const query = new URLSearchParams(Object.entries(filters).filter(([, v]) => v))
  const { data, error, reload, loading } = useApi<Page<Account>>('/admin/users?page=' + page + '&size=' + size + '&' + query)
  function change(u: Account) {
    const suspend = u.status === 'ACTIVE'
    setAction({
      title: suspend ? 'Suspend account' : 'Restore access',
      path: '/admin/users/' + u.id + '/status', change: { status: suspend ? 'SUSPENDED' : 'ACTIVE' }, danger: suspend,
      detail: u.fullName + ' (' + u.email + ')' + (suspend ? ' will lose access. Any public listings will disappear.' : ' will be able to sign in again.'),
    })
  }
  return <>
    <Head title="User accounts" sub="Manage access for registered customers and growers." />
    <section className="ws-card">
      <div className="ws-toolbar">
        <SearchBox placeholder="Search name or email" length={254} set={v => filter('q', v)} />
        <select aria-label="Account role" onChange={e => filter('role', e.target.value)}>
          <option value="">All roles</option><option value="CUSTOMER">Customers</option>
          <option value="FARMER">Farmers</option><option value="ADMIN">Administrators</option>
        </select>
        <select aria-label="Account status" onChange={e => filter('status', e.target.value)}>
          <option value="">All statuses</option><option value="ACTIVE">Active</option><option value="SUSPENDED">Suspended</option>
        </select>
      </div>
      {error ? <Failure error={error} retry={reload} /> : !data || loading ? <Skeleton /> : <>
        {data.items.length ? <table aria-label="Registered users">
          <thead><tr><th>Account</th><th>Role</th><th>Joined</th><th>Status</th><th>Access</th></tr></thead>
          <tbody>{data.items.map(u => <tr key={u.id}>
            <td><strong>{u.fullName}</strong><small>{u.email}</small></td><td data-key="Role">{label(u.role)}</td>
            <td data-key="Joined">{date(u.createdAt)}</td><td data-key="Status"><Badge value={u.status} /></td>
            <td>{u.role === 'ADMIN' ? 'Protected' : <button className="ws-btn" onClick={() => change(u)}>
              {u.status === 'ACTIVE' ? 'Suspend' : 'Restore'}</button>}</td>
          </tr>)}</tbody>
        </table> : <Empty icon={Users} title="No matching accounts">Try another name, email or filter.</Empty>}
        <Pager {...data} set={setPage} />
      </>}
    </section>
    {action && <Decision action={action} close={() => setAction(undefined)} reload={reload} />}
  </>
}

function Reviews() {
  const [action, setAction] = useState<Action>()
  const [status, setStatus] = useState('PENDING')
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const { data, error, reload, loading } = useApi<Page<Farm>>('/admin/farmers?status=' + status + '&size=' + size + '&page=' + page + '&q=' + encodeURIComponent(query))
  const items = data?.items
  function review(farm: Farm, approve: boolean) {
    setAction({
      title: approve ? 'Approve farm' : 'Reject farm',
      path: '/admin/farmers/' + farm.userId + '/verification',
      detail: farm.farmName + (approve ? ' can publish products. Existing published listings may reappear.' :
        ' will be hidden until approved. Explain what the grower needs to change.'),
      change: { decision: approve ? 'APPROVED' : 'REJECTED' }, danger: !approve,
    })
  }
  return <>
    <Head title="Farmer reviews" sub="Check public details before approving a storefront." />
    <section className="ws-card">
      <div className="ws-toolbar">
        <SearchBox placeholder="Search farms or locations" set={text=>{setPage(0);setQuery(text)}} />
        <select aria-label="Review status" onChange={e => { setStatus(e.target.value); setPage(0) }}>
          {['PENDING','APPROVED','REJECTED'].map(s => <option key={s} value={s}>{label(s)}</option>)}
        </select>
      </div>
      {error ? <Failure error={error} retry={reload} /> : !items || !data || loading ? <Skeleton /> : <>
        {items.length ? items.map(farm =>
          <details className="ws-review" key={farm.userId}>
            <summary><strong>{farm.farmName}</strong> <Badge value={farm.verification} /></summary>
            <div className="ws-stack">
              <p>{[...new Set([farm.farmerName, farm.location, farm.city, farm.district, farm.state].filter(Boolean))].join(' · ')}</p>
              <p>{farm.description || 'This farm has not completed its profile.'}</p>
              {farm.specialties && <p><strong>Specialties</strong> {farm.specialties}</p>}
              {farm.reason && <p><strong>Previous feedback</strong> {farm.reason}</p>}
              <div className="ws-actions">
                {farm.verification !== 'REJECTED' && <button className="ws-btn" onClick={() => review(farm, false)}>Reject</button>}
                {farm.verification !== 'APPROVED' && farm.description &&
                  <button className="ws-btn ws-primary" onClick={() => review(farm, true)}>Approve</button>}
              </div>
            </div>
          </details>) : <Empty icon={ClipboardCheck} title="No matching farms">Try another status or page.</Empty>}
        <Pager {...data} set={setPage} />
      </>}
    </section>
    {action && <Decision action={action} close={() => setAction(undefined)} reload={reload} />}
  </>
}

function Moderation() {
  const [action, setAction] = useState<Action>()
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const [hiddenOnly,setHidden] = useState(location.hash.includes('?hidden=true'))
  const { data, error, reload, loading } = useApi<Page<Product>>((hiddenOnly?'/admin':'')+'/products?page=' + page + '&size=' + size + '&q=' + encodeURIComponent(query))
  function moderate(id: string, name?: string) {
    const hidden = !hiddenOnly
    setAction({
      title: hidden ? 'Hide listing' : 'Restore listing',
      path: '/admin/products/' + id + '/moderation', change: { hidden }, danger: hidden,
      detail: hidden ? name + ' will disappear from the public catalogue.' :
        'Remove the moderation block from listing #' + id + '. Its publication and farm approval settings still apply.',
    })
  }
  return <>
    <Head title="Product moderation" sub="Review public listings and restore moderated products." />
    <section className="ws-card">
      <div className="ws-toolbar">
        <SearchBox placeholder="Search products" set={q => { setQuery(q); setPage(0) }} />
        <select aria-label="Listing visibility" value={hiddenOnly?'hidden':'public'}
          onChange={e=>{setHidden(e.target.value==='hidden');setPage(0)}}>
          <option value="public">Public listings</option><option value="hidden">Hidden listings</option>
        </select>
      </div>
      {error ? <Failure error={error} retry={reload} /> : !data || loading ? <Skeleton /> : <>
        {data.items.length ? <table aria-label="Product moderation">
          <thead><tr><th>Product</th><th>Category</th><th>Price</th><th>Listing</th><th>Action</th></tr></thead>
          <tbody>{data.items.map(p => <tr key={p.id}>
            <td><ProductCell product={p} /></td>
            <td data-key="Category">{label(p.category)}</td>
            <td data-key="Price">{money(p.price)} / {unit(p.unit)}</td>
            <td>{hiddenOnly?'Hidden':<a className="ws-link" href={'#product/' + p.id}>Inspect<ArrowUpRight size={14} /></a>}</td>
            <td><button className="ws-btn" onClick={() => moderate(String(p.id), p.name)}>{hiddenOnly?'Restore':'Hide'}</button></td>
          </tr>)}</tbody>
        </table> : <Empty title="No listings found" icon={Package}>Try another visibility or search term.</Empty>}
        <Pager {...data} set={setPage} />
      </>}
    </section>
    {action && <Decision action={action} close={() => setAction(undefined)} reload={reload} />}
  </>
}

function ProductReviews() {
  const [page,setPage] = useState(0)
  const [action,setAction] = useState<Action>()
  const {data,error,reload} = useApi<Page<Comment>>('/admin/reviews?page='+page)
  return <>
    <Head title="Product reviews" sub="Manage feedback from customers with delivered orders."/>
    <section className="ws-card">
      {error ? <Failure error={error} retry={reload}/> : !data ? <Skeleton/> : <>
        {data.items.length ? data.items.map(review=><article key={review.id} className="ws-review ws-stack">
          <div className="ws-row"><strong>{review.product} · {review.rating} / 5</strong>
            <Badge value={review.hidden?'HIDDEN':'PUBLISHED'}/></div>
          <p>{review.message}</p>
          <div className="ws-row"><small>{date(review.updatedAt)} · Verified purchase</small>
            <button className="ws-btn" onClick={()=>setAction({
              title:review.hidden?'Restore review':'Hide review',path:'/admin/reviews/'+review.id+'/moderation',
              change:{hidden:!review.hidden},danger:!review.hidden,
              detail:review.hidden?'Include this review in the public rating again?':'Remove this review from the public rating?',
            })}>{review.hidden?'Restore':'Hide'}</button></div>
        </article>) : <Empty icon={MessageSquare} title="No reviews yet">Customer feedback will appear here after delivery.</Empty>}
        <Pager {...data} set={setPage}/>
      </>}
    </section>
    {action && <Decision action={action} close={()=>setAction(undefined)} reload={reload}/>}
  </>
}

export function Admin({ page }: { page: string }) {
  if (page === 'reviews') return <ProductReviews />
  if (page === 'users') return <UserManagement />
  if (page === 'farmers') return <Reviews />
  if (page === 'products') return <Moderation />
  return <Overview />
}
