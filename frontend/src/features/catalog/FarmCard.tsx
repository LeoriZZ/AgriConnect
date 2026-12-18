import { ArrowUpRight, BadgeCheck, MapPin, Sprout } from 'lucide-react'
import { ProduceImage } from '../../components/ProduceImage'
import type { Farm, Product } from '../../types/api'
import { useFarms } from './useFarms'
import './cards.css'

export function farmRegion(farm: Farm) {
  return [...new Set([farm.city, farm.district, farm.state].filter(Boolean))].join(', ')
}

export function Verification({ farm }: { farm: Farm }) {
  if (!farm.verified) return null
  return <span className="ag-verified"><BadgeCheck aria-hidden size={17} />{farm.demo ? 'Verified demo farm' : 'Verified farm'}</span>
}

export function FarmCard({ farm, samples }: { farm: Farm; samples?: Product[] | undefined }) {
  const { previews } = useFarms()
  const products = samples ?? previews.get(farm.slug) ?? []
  return <a className="ag-farm-card" href={'#farm/' + farm.slug}>
    <span className="ag-farm-mosaic" aria-hidden="true">
      {products.length ? products.map(p => <ProduceImage product={p} key={p.id} />) : <Sprout size={38} />}
    </span>
    <div className="ag-farm-copy">
      <Verification farm={farm} />
      <h3>{farm.farmName}</h3>
      <p><MapPin size={15} aria-hidden />{farmRegion(farm)}</p>
      <span className="ag-farm-arrow"><ArrowUpRight aria-hidden size={21} /></span>
    </div>
  </a>
}
