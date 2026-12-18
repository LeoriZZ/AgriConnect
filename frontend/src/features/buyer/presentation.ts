import type { Address, Cart, OrderItem } from '../../types/api'

export function groupByFarm<T extends { farmer: string }>(lines: T[]) {
  const groups = new Map<string, T[]>()
  for (const line of lines) {
    const group = groups.get(line.farmer)
    if (group) group.push(line)
    else groups.set(line.farmer, [line])
  }
  return Array.from(groups)
}

export function validOrderId(id: string) {
  return /^[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i.test(id)
}

// One farm may already have shipped, even when the overall order is still pending.
export function showCancellation(items: OrderItem[]) {
  const active = items.filter(item => item.status !== 'CANCELLED')
  return active.length > 0 && active.every(item => ['PENDING', 'CONFIRMED', 'PREPARING'].includes(item.status))
}

export type Intent = { signature: string; key: string }

// Retry a reviewed checkout without submitting the same order twice.
export function checkoutIntent(previous: Intent | null, cart: Cart, selected: Address, coupon?:string): Intent {
  const signature = JSON.stringify([cart, selected.id, selected.address, coupon])
  return previous?.signature === signature ? previous : { signature, key: crypto.randomUUID() }
}
