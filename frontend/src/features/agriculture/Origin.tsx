import { useState } from 'react'
import { Scale, Sprout, Star } from 'lucide-react'
import { Failure,Skeleton } from '../../components/Feedback'
import { ProduceImage } from '../../components/ProduceImage'
import { useApi } from '../../hooks/useApi'
import type { Farm, Product, Season } from '../../types/api'
import { date,money,unit } from '../../utils/format'
import { farmRegion } from '../catalog/FarmCard'
import { Crumbs } from '../catalog/Listing'
import { months,harvestAge,firstAvailablePrice } from './guide'
import { Request } from './Trade'

export function Origin({product:p,farm}:{product:Product;farm:Farm}) {
  const seasons=useApi<Season[]>(p.crop?'/seasons':null)
  const window=seasons.data?.find(g=>g.crop===p.crop)
  const age=harvestAge(p.harvestDate)
  const rows=[['Origin',farmRegion(farm)],['Variety',p.variety],['Picked',p.harvestDate && date(p.harvestDate)+(age===0?' · Today':age>0?' · '+age+(age===1?' day ago':' days ago'):'')],
    ['Growing methods',p.growing],['Storage advice',p.storage],['Expected availability',p.expected],['Batch',p.batch]]
  return <section className="field-card field-stack origin" aria-label="Farm to door">
    <div className="field-row"><div><span className="overline"><Sprout size={17}/> Shared by {farm.farmName}</span>
      <h2 className="field-heading">Farm to door</h2></div>
      <div className="field-tools">
        <a href={'#compare/'+p.id} className="btn secondary small"><Scale size={16}/>Compare prices</a>
        {!farm.demo && <Request product={p}/>}
      </div>
    </div>
    <dl>{rows.map(([name,value])=>value?<div key={name}><dt>{name}</dt><dd>{value}</dd></div>:null)}</dl>
    <p className="field-muted">Farm approval covers the storefront. Harvest and growing details come from the seller.</p>
    <a className="field-link" href="#seasons">Karnataka harvest guide · {window?.months.length?window.months.map(n=>months[n-1]).join(', '):'Explore calendar'} →</a>
  </section>
}

type Offer={listing:Product;farm:string;district:string;verified:boolean;perUnit:number}
export function Compare({id}:{id:string}) {
  const [grams,set]=useState('1000')
  const result=useApi<Offer[]>('/compare/'+id+'?grams='+grams)
  const page=result.data
  if(result.error) return <Failure error={result.error} retry={result.reload}/>
  if(!page) return <Skeleton count={3}/>
  const p=page[0]?.listing
  const best=firstAvailablePrice(page)
  const kg=p?.unit==='KG'
  const enough=new Set(page.map(row=>row.listing.farmer)).size>1
  const labels=['Listing','Farm & district','Price / '+(grams==='500'?'500 g':p?unit(p.unit):'unit'),'Available','Harvest','Reviews']
  return <div className="field-stack"><Crumbs current="Compare produce" parent={['#product/'+id,'Back to listing']}/>
    <div className="field-row"><h1 className="field-heading">Compare prices</h1>
      {kg && <select aria-label="Compare weight" className="field-select" value={grams} onChange={e=>set(e.target.value)}><option value="1000">Per kilogram</option><option value="500">Per 500 g</option></select>}
    </div>
    <p className="field-muted">{p?.variety && <strong>{p.variety} · </strong>}Same crop, declared variety and selling unit. Ratings come from verified purchases.</p>
    {!enough && <p className="field-card">We need two farms listing a matching crop, variety and unit. Listings with missing variety details are excluded.</p>}
    {p && <table className="offer-table" aria-label="Equivalent produce offers"><thead><tr>{labels.map(l=><th scope="col" key={l}>{l}</th>)}</tr></thead>
      <tbody>{page.map(({listing:l,farm,district,verified,perUnit})=><tr key={l.id}>
        <td><a href={'#product/'+l.id}><ProduceImage product={l}/><strong>{l.name} ↗</strong></a></td>
        <td data-label={labels[1]}><div>{farm}<small>{district}{verified?' · Verified farm':''}</small></div></td>
        <td data-label={labels[2]}><div><strong>{money(perUnit)}</strong>{l.available && perUnit===best && <small>Lowest in stock</small>}</div></td>
        <td data-label={labels[3]}>{l.available?l.availableQty+' '+unit(l.unit):'Sold out'}</td>
        <td data-label={labels[4]}>{date(l.harvestDate)}</td>
        <td data-label={labels[5]}>{l.reviewCount?<span><Star size={15}/>{l.averageRating} ({l.reviewCount})</span>:'No reviews'}</td>
      </tr>)}</tbody></table>}
    <a className="field-link" href="#shop">Explore more produce →</a>
  </div>
}
