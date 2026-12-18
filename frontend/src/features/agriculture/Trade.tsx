import { useState } from 'react'
import { Boxes, Ticket, CalendarDays } from 'lucide-react'
import { useApi } from '../../hooks/useApi'
import { api } from '../../services/api'
import type { Product,Unit } from '../../types/api'
import { money,unit,date } from '../../utils/format'
import { today } from './guide'
import { Dialog } from '../../components/Dialog'
import { Failure,Skeleton } from '../../components/Feedback'
import { Pager,useSave } from './Common'
import { useAuth } from '../auth/AuthContext'

type Quote={offered:number;price:number;validUntil:string;availableOn:string;notes:string}
type Deal={id:number;productId:number;name:string;unit:Unit;farm:string;quantity:number;needed:string;requirements:string;status:string;quote:Quote|null}

export function Request({product}:{product:Product}) {
  const {user}=useAuth()
  const [key,open]=useState('')
  const {save,busy,feedback}=useSave()
  if(!user) return <a className="btn small" href={'#login?next=product/'+product.id}>Sign in for bulk</a>
  if(user.role!=='CUSTOMER') return null
  return <>
    <button className="btn small" onClick={()=>open(crypto.randomUUID())}><Boxes size={16}/> Request bulk quote</button>
    {key && <Dialog title="Request a bulk quote" onClose={()=>open('')}>
      <form className="field-form" onSubmit={e=>{
        e.preventDefault()
        const data=Object.fromEntries(new FormData(e.currentTarget))
        void save(()=>api('/me/bulk','POST',{...data,quantity:Number(data.quantity),productId:product.id,requestKey:key}),'Request sent',()=>{location.hash='account/bulk'})
      }}>
        <strong>{product.name} · {money(product.price)} / {unit(product.unit)}</strong>
        <label>Quantity ({unit(product.unit)})<input name="quantity" type="number" min={product.unit==='KG'?1.001:2} step={product.unit==='KG'?.001:1} max={999999999} required/></label>
        <label>Preferred delivery or collection date<input type="date" name="needed" min={today()} required/></label>
        <label>Requirements (optional)<textarea name="requirements" rows={3} maxLength={500} placeholder="Packaging or collection preferences"/></label>
        <p>Ask about future availability, even beyond current stock. Keep personal details private. No stock is reserved.</p>
        {feedback}<button className="btn" disabled={busy}>Send request</button>
      </form>
    </Dialog>}
  </>
}

function Proposal({deal:d,close,refresh}:{deal:Deal;close:()=>void;refresh:()=>void}) {
  const {save,busy,feedback}=useSave()
  const [available,set]=useState(d.needed)
  return <Dialog title="Prepare quotation" onClose={close}>
    <form className="field-form" onSubmit={e=>{
      e.preventDefault()
      const data=Object.fromEntries(new FormData(e.currentTarget))
      void save(()=>api('/me/bulk/'+d.id+'/quote','PUT',{...data,offered:Number(data.offered),price:Number(data.price)}),'Quotation sent',refresh)
    }}>
      <strong>{d.name} · requested {d.quantity} {unit(d.unit)}</strong>
      <label>Offered quantity<input name="offered" type="number" min={d.unit==='KG'?.001:1} step={d.unit==='KG'?.001:1} defaultValue={d.quantity} required/></label>
      <label>Price per {unit(d.unit)} (₹)<input type="number" min=".01" step=".01" name="price" required/></label>
      <label>Available on<input name="availableOn" type="date" min={today()} max={d.needed} value={available} onChange={e=>set(e.target.value)} required/></label>
      <label>Valid through<input name="validUntil" type="date" min={today()} max={available} required/></label>
      <label>Notes (optional)<textarea name="notes" maxLength={500}/></label>
      {feedback}<button className="btn" disabled={busy}>Send quotation</button>
    </form>
  </Dialog>
}

export function Bulk({seller=false}:{seller?:boolean}) {
  const [page,setPage]=useState(0)
  const state=useApi<Deal[]>('/me/bulk?page='+page)
  const [deal,set]=useState<Deal>()
  const {save,busy,feedback}=useSave()
  function reload() {set(undefined);state.reload()}
  function action(d:Deal,label:string) {
    return <button className={label==='Accept'?'btn small':'btn secondary small'} disabled={busy}
      onClick={()=>save(()=>api('/me/bulk/'+d.id+'/decision/'+label.toUpperCase(),'PUT'),'Request updated',reload)}>{label}</button>
  }
  return <div className="field-stack">
    {seller && <h1 className="field-heading">Bulk requests</h1>}
    <div className="field-row"><p className="field-muted">Accepted quotes are agreements awaiting fulfilment. No order, delivery or stock reservation is created.</p>
      <button className="field-link" onClick={reload}>Refresh</button></div>
    {feedback}
    {state.error?<Failure error={state.error} retry={reload}/>:!state.data?<Skeleton/>:state.data.length===0?
      <p className="field-card">{seller?'New requests for your produce will appear here.':'Select “Request bulk quote” on a product page to contact the farm.'}</p>:
      state.data.map(d=><article key={d.id} className="field-card field-stack">
        <div className="field-row"><span className="overline"><Boxes size={18}/>Request #{d.id}</span><span className="field-badge">{d.status}</span></div>
        <div><h2>{d.name} · {d.quantity} {unit(d.unit)}</h2><p>{d.farm} · Needed by {date(d.needed)}</p></div>
        {d.requirements && <p>{d.requirements}</p>}
        {d.quote && <div className="field-offer"><strong>{money(d.quote.price)} per {unit(d.unit)} · {d.quote.offered} {unit(d.unit)} offered</strong>
          <p>Available {date(d.quote.availableOn)} · Valid through {date(d.quote.validUntil)}</p>{d.quote.notes}</div>}
        <div className="field-tools">
          {d.status==='REQUESTED' && (seller?<button className="btn small" onClick={()=>set(d)}>Prepare quote</button>:action(d,'Cancel'))}
          {d.status==='QUOTED' && (seller?action(d,'Withdraw'):<>{action(d,'Accept')}{action(d,'Reject')}</>)}
        </div>
      </article>)}
    <Pager page={page} change={setPage} more={state.data?.length===10}/>
    {deal && <Proposal deal={deal} close={()=>set(undefined)} refresh={reload}/>}
  </div>
}

type Promo={active:boolean;used:number;terms:{code:string;amount:number;minimum:number;kind:string;starts:string;ends:string;quota:number;cap:number|null}}
export function Promotions({admin}:{admin:boolean}) {
  const list=useApi<Promo[]>('/me/promotions')
  const [open,set]=useState(false)
  const {save,busy,feedback}=useSave()
  return <div className="field-stack">
    <div className="field-row"><h1 className="field-heading">Promotions</h1><button className="btn small" onClick={()=>set(true)}>New promotion</button></div>
    <p>Discounts apply to {admin?'the whole marketplace':'your farm’s items only'}. Share codes with eligible buyers. Cancelled orders still count toward usage.</p>
    {!open && feedback}
    {list.error?<Failure error={list.error} retry={list.reload}/>:!list.data?<Skeleton/>:!list.data.length?<p className="field-card">Create a code to offer your first discount.</p>:
      list.data.map(({terms:t,active,used})=><article key={t.code} className="field-card field-stack">
        <div className="field-row"><span className="overline"><Ticket size={19}/>{t.code}</span>
          <span className="field-badge">{!active?'Paused':used>=t.quota?'Used up':today()>t.ends?'Expired':today()<t.starts?'Scheduled':'Active'}</span></div>
        <h2>{t.kind==='PERCENT'?t.amount+'%':money(t.amount)} off · minimum {money(t.minimum)}{t.cap?' · up to '+money(t.cap):''}</h2>
        <div className="field-row"><CalendarDays size={17}/>{date(t.starts)} – {date(t.ends)} · {used} / {t.quota} used
          <button className="btn secondary small" disabled={busy} onClick={()=>save(()=>api('/me/promotions/'+t.code+'?active='+!active,'PUT'),'Promotion updated',list.reload)}>{active?'Pause':'Enable'}</button></div>
      </article>)}
    {open && <Dialog title="Create promotion" onClose={()=>set(false)}>
      <form className="field-form" onSubmit={e=>{
        e.preventDefault()
        const t=Object.fromEntries(new FormData(e.currentTarget))
        void save(()=>api('/me/promotions','POST',{...t,code:String(t.code).toUpperCase(),amount:Number(t.amount),minimum:Number(t.minimum),cap:Number(t.cap)||null,quota:Number(t.quota)}),'Promotion created',()=>{set(false);list.reload()})
      }}>
        <label>Coupon code<input name="code" required pattern="[a-zA-Z0-9_\-]{3,24}" placeholder="HARVEST10"/></label>
        <label>Discount type<select name="kind"><option value="PERCENT">Percentage</option><option value="FIXED">Fixed amount (₹)</option></select></label>
        <div className="field-pair">
          <label>Value<input type="number" name="amount" step=".01" min=".01" required/></label>
          <label>Usage limit<input type="number" min="1" max="1000000" name="quota" required/></label>
          <label>Minimum (₹)<input type="number" name="minimum" defaultValue="0" min="0" step=".01" required/></label>
          <label>Optional cap (₹)<input type="number" name="cap" min=".01" step=".01"/></label>
          <label>Starts<input type="date" name="starts" defaultValue={today()} required/></label>
          <label>Ends<input type="date" name="ends" required/></label>
        </div>
        {feedback}<button className="btn" disabled={busy}>Create code</button>
      </form>
    </Dialog>}
  </div>
}
