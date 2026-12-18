import type { Farm, Season, Product } from '../../types/api'

export const months = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec']
export const today = () => new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Kolkata'}).format(new Date())
export const currentMonth = () => Number(today().slice(5,7))
export const harvestAge = (harvest:string, now=today()) => Math.floor((Date.parse(now)-Date.parse(harvest))/86400000)
export function upcoming(groups:Season[],month:number) {
  return groups.filter(g=>g.months.includes(month%12+1) && !g.months.includes(month))
}

// The shopper's reference point stays in memory in this tab.
export function distance(a:number,b:number, farm:Farm) {
  const {latitude:x,longitude:y}=farm
  if(x==null || y==null || ![a,b,x,y].every(Number.isFinite) || Math.abs(a)>90 || Math.abs(x)>90 ||
    Math.abs(b)>180 || Math.abs(y)>180) return null
  const r=Math.PI/180
  const h=Math.sin((x-a)*r/2)**2+Math.cos(a*r)*Math.cos(x*r)*Math.sin((y-b)*r/2)**2
  return Math.round(12742*Math.asin(Math.sqrt(Math.min(1,h))))
}

export function matches(f:Farm,q:string,area:string,category:string,verified:boolean) {
  return (!verified || f.verified) && (!category || f.categories.includes(category))
    && (!area || [f.city,f.district,f.state].includes(area))
    && [f.publicName,f.farmName,f.city,f.district,f.state,f.specialties].join(' ').toLowerCase().includes(q.trim().toLowerCase())
}

// The API already sorted and normalized these prices. Only compare purchasable offers.
export function firstAvailablePrice(offers: {listing:Pick<Product,'available'|'farmer'>;perUnit:number}[]) {
  const available = offers.filter(o=>o.listing.available)
  return new Set(available.map(o=>o.listing.farmer)).size > 1 ? available[0]?.perUnit : undefined
}
