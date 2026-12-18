import { api } from '../../services/api'
import type { Address, Order } from '../../types/api'

export const addresses = '/me/addresses'
export const orders = '/me/orders'

export function saveAddress(address: Address['address'], id?: number) {
  return id === undefined ? api<Address>(addresses, 'POST', address)
    : api<Address>(addresses + '/' + id, 'PUT', address)
}

export function removeAddress(id: number) {
  return api<void>(addresses + '/' + id, 'DELETE')
}

export function makePrimary(id: number) {
  return api<Address>(addresses + '/' + id + '/default', 'PUT')
}

export function placeOrder(addressId: number, idempotencyKey: string, coupon?: string) {
  return api<Order>(orders, 'POST', { addressId, idempotencyKey, coupon })
}

export function cancelOrder(id: string) {
  return api<Order>(orders + '/' + id + '/cancel', 'POST')
}

export function failureMessage(reason: unknown) {
  return reason instanceof Error ? reason.message : 'Unable to save. Please try again.'
}
