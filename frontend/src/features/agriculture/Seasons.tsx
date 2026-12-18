import { useState } from 'react'
import { CalendarDays, Sprout } from 'lucide-react'
import { Failure, Skeleton } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import type { Season,Product } from '../../types/api'
import { ProductGrid } from '../catalog/Listing'
import { api } from '../../services/api'
import { months, currentMonth, upcoming } from './guide'
import { Pager,useSave } from './Common'

export function Seasons() {
  const groups=useApi<Season[]>('/seasons')
  const [month,setMonth]=useState(currentMonth)
  const [family,setFamily]=useState('')
  const [crop,setCrop]=useState('')
  const [page,setPage]=useState(0)
  const results=useApi<Product[]>('/harvest?'+new URLSearchParams({month:String(month),family,crop,page:String(page)}))
  const all=groups.data || []
  const selection=all.filter(g=>!family || family===g.family)
  const now=selection.filter(g=>g.months.includes(month))
  const next=upcoming(selection,month)
  function choose(m:number) {setMonth(m); setPage(0); setCrop('')}
  return <div className="field-stack">
    <div className="season-mast">
      <div><span className="overline"><CalendarDays size={18}/> Karnataka · Harvest guide</span>
        <h1>The seasonal calendar</h1>
        <p>Choose a month to see typical harvests. Local conditions vary, so check each listing for stock.</p></div>
      <img src="/harvest-compact.webp" width="870" height="580" alt=""/>
    </div>
    <div className="field-card field-stack">
      <div className="field-row">
        <button className="field-link" onClick={()=>choose(currentMonth())}><Sprout size={18}/> This month · {months[currentMonth()-1]}</button>
        <select className="field-select" aria-label="Season category" value={family} onChange={e=>{setFamily(e.target.value);choose(month)}}>
          <option value="">All categories</option>
          {[...new Set(all.filter(g=>g.months.length).map(g=>g.family))].map(f=><option key={f}>{f}</option>)}
        </select>
      </div>
      <fieldset className="month-strip" aria-label="Harvest month">{months.map((m,i)=><button key={m} aria-current={i+1===currentMonth()?'date':undefined} onClick={()=>choose(i+1)} aria-pressed={i+1===month}>
        {m}<span aria-hidden>{selection.filter(g=>g.months.includes(i+1)).map(g=><i key={g.crop}/>)}</span>
      </button>)}</fieldset>
      {groups.error ? <Failure error={groups.error} retry={groups.reload}/> : groups.loading ? <Skeleton/> : <>
        <div className="crop-list" aria-live="polite"><strong>{months[month-1]} harvests</strong>
          {now.map(g=><button key={g.crop} aria-pressed={crop===g.crop} onClick={()=>{setCrop(g.crop===crop?'':g.crop);setPage(0)}}>{g.label}</button>)}
          {!now.length && 'No recorded harvests for these filters.'}
        </div>
        <p className="field-muted">Starting in {months[month%12]} · {next.map(g=>g.label).join(', ') || 'No new windows recorded'}</p>
        {crop && <p className="field-muted">Reference · {now.find(g=>g.crop===crop)?.source}</p>}
      </>}
    </div>
    <div className="field-row"><h2 className="field-heading">At the market now</h2><a className="field-link" href="#shop">All produce →</a></div>
    {results.error ? <Failure error={results.error} retry={results.reload}/> : !results.data ? <Skeleton/> :
      results.data.length ? <ProductGrid products={results.data}/> : <p className="field-card">No current listings match this harvest window.</p>}
    <Pager page={page} change={setPage} more={results.data?.length===12}/>
  </div>
}

export function SeasonAdmin() {
  const list=useApi<Season[]>('/seasons')
  const [id,setId]=useState('mango')
  const {save,busy,feedback}=useSave()
  const group=list.data?.find(g=>g.crop===id)
  if(list.error) return <Failure error={list.error} retry={list.reload}/>
  if(!group) return <Skeleton/>
  return <div className="field-stack"><h1 className="field-heading">Regional calendar</h1>
    <form key={id} className="field-card field-form" onSubmit={e=>{
      e.preventDefault()
      const data=new FormData(e.currentTarget)
      void save(()=>api('/admin/seasons/'+id,'PUT',{months:data.getAll('month').map(Number),source:data.get('source')}),'Calendar updated',list.reload)
    }}>
      <div><label htmlFor="calendar-crop">Crop</label><select id="calendar-crop" value={id} onChange={e=>setId(e.target.value)}>{list.data?.map(g=><option key={g.crop} value={g.crop}>{g.label}</option>)}</select></div>
      <fieldset><legend>Karnataka harvest months</legend><div className="field-checks">{months.map((m,i)=>
        <label key={m}><input name="month" type="checkbox" value={i+1} defaultChecked={group.months.includes(i+1)}/>{m}</label>)}</div></fieldset>
      <p>Clear all months to remove this crop from the calendar. Listings will stay available.</p>
      <label>Reference or regional source<input name="source" required maxLength={180} defaultValue={group.source}/></label>
      {feedback}<button className="btn" disabled={busy}>Save calendar</button>
    </form></div>
}
