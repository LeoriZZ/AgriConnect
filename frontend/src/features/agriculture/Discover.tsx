import { useState } from 'react'
import { Paging } from '../../components/Paging'
import type { Farm, Product, Page } from '../../types/api'
import { Heart,MapPin,Navigation,Search } from 'lucide-react'
import { Failure,Skeleton } from '../../components/Feedback'
import { api } from '../../services/api'
import { useApi } from '../../hooks/useApi'
import { useAuth } from '../auth/AuthContext'
import { FarmCard } from '../catalog/FarmCard'
import { useFarms } from '../catalog/useFarms'
import { distance,matches } from './guide'
import { useSave } from './Common'
import '../catalog/catalog.css'

export function Follow({slug}:{slug:string}) {
  const {user}=useAuth()
  const path='/me/favourites'
  const state=useApi<string[]>(user?.role==='CUSTOMER'?path:null)
  const {save,feedback,busy}=useSave()
  if(user?.role!=='CUSTOMER') return null
  if(state.error) return <Failure error={state.error} retry={state.reload}/>
  const saved=state.data?.includes(slug)
  return <div>{feedback}<button className="btn secondary small" disabled={busy || state.loading}
    onClick={()=>save(()=>api(path+'/'+slug,saved?'DELETE':'PUT'),saved?'Farm removed':'Saved to favourite farms',state.reload)}>
    <Heart size={16} fill={saved?'currentColor':'none'}/>{saved?'Unfollow farm':'Follow farm'}</button></div>
}

export function Discover({saved=false}:{saved?:boolean}) {
  const {farms,loading,error,reload}=useFarms()
  const fav=useApi<string[]>(saved?'/me/favourites':null)
  const [q,query]=useState('')
  const [area,locate]=useState('')
  const [category,filter]=useState('')
  const [verified,verify]=useState(false)
  const [point,set]=useState<[number,number]>()
  const [requested,select]=useState(0)
  const choices=farms.filter(f=>!saved || fav.data?.includes(f.slug))
  const rows=choices.filter(f=>matches(f,q,area,category,verified))
    .map(f=>({f,km:point?distance(...point,f):null})).filter(r=>!point || r.km!==null)
    .sort((a,b)=>(a.km??0)-(b.km??0))
  const page=Math.min(requested,Math.max(0,Math.ceil(rows.length/16)-1))
  const subset=rows.slice(page*16,(page+1)*16)
  const filterActive=!!(saved||point||q||area||category||verified)
  const path=filterActive ? '?slugs='+subset.map(r=>encodeURIComponent(r.f.slug)).join(',') : '?page='+page
  const extras=useApi<Page<{farm:Farm;samples:Product[]}>>(farms.length>16 && subset.length ? '/farmers'+path : null)
  if(error || fav.error) return <Failure error={error || fav.error} retry={error?reload:fav.reload}/>
  if(loading || fav.loading) return <Skeleton count={3}/>
  return <div className="field-stack">
    {!saved && <>
      <div className="ag-title"><h1>Meet the farmers</h1>
        <label className="ag-search"><Search size={18}/><input aria-label="Search farms" type="search" value={q} placeholder="Grower, farm or specialty" onChange={e=>query(e.target.value)}/></label>
      </div>
      <div className="field-tools">
        <MapPin size={19}/><select aria-label="Choose location" className="field-select" value={area} onChange={e=>locate(e.target.value)}>
          <option value="">All locations</option>
          {[...new Set(farms.flatMap(f=>[f.city,f.district,f.state]))].filter(Boolean).sort().map(x=><option key={x}>{x}</option>)}
        </select>
        <select aria-label="Available produce" className="field-select" value={category} onChange={e=>filter(e.target.value)}>
          <option value="">All produce</option>{[...new Set(farms.flatMap(f=>f.categories))].sort().map(x=><option key={x}>{x}</option>)}
        </select>
        <label><input type="checkbox" checked={verified} onChange={e=>verify(e.target.checked)}/> Verified only</label>
        <details className="nearby"><summary><Navigation size={16}/> {point?'Nearest first':'Nearby farms'}</summary>
          <form className="field-form field-card" onSubmit={e=>{
            e.preventDefault()
            const form=new FormData(e.currentTarget)
            set([Number(form.get('lat')),Number(form.get('lon'))])
            e.currentTarget.closest('details')?.removeAttribute('open')
          }}>
            <p>Use your town’s coordinates. Only farms sharing an approximate location appear. Your point stays in this tab.</p>
            <label>Latitude<input name="lat" type="number" min="-90" max="90" step="any" required/></label>
            <label>Longitude<input name="lon" type="number" min="-180" max="180" step="any" required/></label>
            <button className="btn small">Show nearest</button>
          </form>
        </details>
        {(area||category||point||verified||q) && <button className="field-link" onClick={()=>{query('');locate('');filter('');verify(false);set(undefined)}}>Reset filters</button>}
      </div>
    </>}
    {extras.error ? <Failure error={extras.error} retry={extras.reload}/> : extras.loading ? <Skeleton count={3}/> : rows.length>0 ? <div className="ag-farms">{subset.map(({f,km})=><article key={f.slug} className="field-farm">
      <FarmCard farm={f} samples={extras.data?.items.find(row=>row.farm.slug===f.slug)?.samples}/>
      <div>{km!==null && <strong>Approx. {km} km · straight line</strong>}
        <p>{[f.publicName,f.specialties || f.categories.join(' · ')].filter(Boolean).join(' · ') || 'Visit storefront'}</p>
        <a className="field-link" href={'#farm/'+f.slug}>View produce →</a>
      </div>
    </article>)}</div> :
      <div className="field-card field-stack"><h2>{saved?'No followed farms to show':point?'No matching farms share coordinates':'No matching farms'}</h2>
        <p>{saved?'Open a storefront and follow it to find its produce here.':'Try another location or clear your filters.'}</p>
        {saved && <a className="field-link" href="#farmers">Discover farms →</a>}</div>}
    <Paging page={page} total={rows.length} size={16} set={select}/>
  </div>
}
