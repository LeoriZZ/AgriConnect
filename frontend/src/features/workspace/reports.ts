import type { Order } from '../../types/api'

const month = new Intl.DateTimeFormat('en-IN', { month: 'short', year: '2-digit', timeZone: 'Asia/Kolkata' })
const day = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', timeZone: 'Asia/Kolkata' })
const key = new Intl.DateTimeFormat('sv-SE', { year: 'numeric', month: '2-digit', day: '2-digit', timeZone: 'Asia/Kolkata' })

export function inPeriod(createdAt: string, from: string, until: string) {
  const date = key.format(new Date(createdAt))
  return (!from || date >= from) && (!until || date <= until)
}

export type Summary = {
  orders:number; pending:number
  buckets:{day:string;status:string;orders:number;revenue:number}[]
  top:{id:number;name:string;amount:number;lines:number}[]
}

// The server dates delivered portions by delivery, and other statuses by placement.
export function trend(summary:Summary,daily:boolean,today=new Date()){
  const rows=series([],daily,today)
  for(const bucket of summary.buckets){
    const row=rows.find(r=>r.id===bucket.day.slice(0,daily?10:7))
    if(!row) continue
    if(bucket.status==='DELIVERED'){
      row.Delivered+=bucket.orders
      row.Revenue=Math.round((row.Revenue+bucket.revenue)*100)/100
    }else if(bucket.status==='CANCELLED') row.Cancelled+=bucket.orders
    else row.Open+=bucket.orders
  }
  return rows
}

// Older in-memory report inputs use placement dates.
export function series(orders: Order[], daily: boolean, today = new Date()) {
  const now = new Date(key.format(today) + 'T00:00:00Z')
  if (!daily) now.setUTCDate(1)
  const length = daily ? 7 : 6
  const rows = Array.from({ length }, (_, index) => {
    const period = new Date(now)
    const offset = index + 1 - length
    if (daily) period.setUTCDate(now.getUTCDate() + offset)
    else period.setUTCMonth(now.getUTCMonth() + offset)
    return {
      id: key.format(period).slice(0, daily ? 10 : 7), period: (daily ? day : month).format(period),
      Delivered: 0, Open: 0, Cancelled: 0, Revenue: 0,
    }
  })
  for (const order of orders) {
    const id = key.format(new Date(order.createdAt)).slice(0, daily ? 10 : 7)
    const row = rows.find(r => r.id === id)
    if (!row) continue
    if (order.status === 'DELIVERED') {
      row.Delivered++
      row.Revenue = Math.round((row.Revenue + order.total) * 100) / 100
    } else if (order.status === 'CANCELLED') row.Cancelled++
    else row.Open++
  }
  return rows
}

export function bestSellers(orders: Order[]) {
  const products = new Map<number, { id: number; name: string; lines: number; amount: number }>()
  for (const order of orders) {
    for (const item of order.items) {
      if (item.status !== 'DELIVERED') continue
      const product = products.get(item.productId) || { id: item.productId, name: item.name, lines: 0, amount: 0 }
      product.lines++
      product.amount = Math.round((product.amount + item.subtotal) * 100) / 100
      products.set(item.productId, product)
    }
  }
  return Array.from(products.values()).sort((a,b) => b.amount - a.amount).slice(0,5)
}
