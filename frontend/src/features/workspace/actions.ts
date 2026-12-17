import type { OrderStatus, Product } from '../../types/api'

// Controls mirror the seller transitions allowed by Rules.transition.
// The API still validates current stock, status and ownership for every request.
export const statuses: OrderStatus[] = ['PENDING', 'CONFIRMED', 'PREPARING', 'SHIPPED', 'DELIVERED', 'CANCELLED']
export const next: Partial<Record<OrderStatus, OrderStatus>> = {
  PENDING: 'CONFIRMED', CONFIRMED: 'PREPARING', PREPARING: 'SHIPPED', SHIPPED: 'DELIVERED',
}

export function canCancel(status: OrderStatus) {
  return status === 'PENDING' || status === 'CONFIRMED' || status === 'PREPARING'
}

export function publication(product: Product, approved: boolean) {
  if (product.moderated) return 'HIDDEN'
  if (!product.published) return 'DRAFT'
  return approved ? 'PUBLISHED' : 'ON HOLD'
}
