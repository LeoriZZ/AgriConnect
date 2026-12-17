import { test } from 'node:test'
import assert from 'node:assert/strict'
import { checkoutIntent, groupByFarm, showCancellation, validOrderId } from '../src/features/buyer/presentation.ts'

test('multi-farm checkout groups lines without altering their order or totals', () => {
  const a = { farmer: 'valley', name: 'Mint', subtotal: 34.25 }
  const b = { farmer: 'grove', name: 'Mint', subtotal: 16 }
  const c = { farmer: 'valley', name: 'Rice', subtotal: 70 }
  const items = [a, b, c]
  assert.deepEqual(groupByFarm(items), [['valley', [a, c]], ['grove', [b]]])
  assert.deepEqual(items, [a, b, c])
})

test('missing listing metadata stays separate from named farms', () => {
  const entries = [{ farmer: '' }, { farmer: 'constructor' }, { farmer: 'valley' }]
  assert.deepEqual(groupByFarm(entries).map(([slug]) => slug), ['', 'constructor', 'valley'])
  assert.deepEqual(groupByFarm([]), [])
})

test('order route accepts UUIDs only', () => {
  const id = '72303f44-a31b-44f7-92e9-6949ab574e23'
  assert.ok(validOrderId(id))
  for (const value of ['', '123', id + '/cancel', id + '?other', 'orders/' + id]) assert.equal(validOrderId(value), false)
})

test('cancellation is offered only when every remaining farm has yet to ship', () => {
  const offer = (...statuses) => showCancellation(statuses.map(status => ({ status })))
  assert.ok(offer('PENDING', 'CONFIRMED', 'PREPARING', 'CANCELLED'))
  assert.equal(offer('PENDING', 'SHIPPED'), false)
  assert.equal(offer('CONFIRMED', 'DELIVERED'), false)
  assert.equal(offer('CANCELLED'), false)
  assert.equal(offer(), false)
})

test('only the same reviewed cart and address share the retry key', () => {
  const cart = { items: [{ productId: 12, quantity: 1.5 }], total: 48 }
  const address = { id: 1, address: { line1: 'Market Road' } }
  const first = checkoutIntent(null, cart, address)
  assert.ok(validOrderId(first.key))
  assert.equal(checkoutIntent(first, { ...cart }, { ...address, primary: true }).key, first.key)
  assert.notEqual(checkoutIntent(first, { ...cart, total: 51 }, address).key, first.key)
  assert.notEqual(checkoutIntent(first, cart, { ...address, id: 2 }).key, first.key)
  assert.notEqual(checkoutIntent(first, cart, { ...address, address: { line1: 'Farm Road' } }).key, first.key)
})
