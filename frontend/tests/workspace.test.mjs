import { test } from 'node:test'
import assert from 'node:assert/strict'
import { canCancel, next, publication, statuses } from '../src/features/workspace/actions.ts'
import { series, bestSellers, inPeriod } from '../src/features/workspace/reports.ts'

test('farmer controls follow fulfilment order and stop at final statuses', () => {
  assert.deepEqual(statuses.map(s => next[s]), ['CONFIRMED', 'PREPARING', 'SHIPPED', 'DELIVERED', undefined, undefined])
  assert.deepEqual(statuses.filter(canCancel), ['PENDING', 'CONFIRMED', 'PREPARING'])
})

test('moderation and farm review override published status', () => {
  const listing = { moderated: false, published: true }
  assert.equal(publication(listing, true), 'PUBLISHED')
  assert.equal(publication(listing, false), 'ON HOLD')
  assert.equal(publication({ ...listing, moderated: true }, true), 'HIDDEN')
  assert.equal(publication({ ...listing, published: false }, true), 'DRAFT')
})

test('order charts respect Indian midnight and count only delivered revenue', () => {
  const today = new Date('2026-01-01T00:01:00+05:30')
  const rows = series([
    { status: 'DELIVERED', total: 80.50, createdAt: '2025-12-31T18:29:59Z' },
    { status: 'DELIVERED', total: 32.40, createdAt: '2025-12-31T18:30:00Z' },
    { status: 'PENDING', total: 900, createdAt: today.toISOString() },
    { status: 'CANCELLED', total: 999, createdAt: today.toISOString() },
    { status: 'DELIVERED', total: 123, createdAt: '2025-12-25T12:00:00Z' },
  ], true, today)
  assert.equal(rows.length, 7)
  assert.equal(rows.at(-2).Revenue, 80.50)
  assert.equal(rows.at(-1).id, '2026-01-01')
  assert.equal(rows.at(-1).Revenue, 32.40)
  assert.equal(rows.at(-1).Cancelled, 1)
  assert.equal(rows.at(-1).Open, 1)
  assert.equal(rows.reduce((sum, row) => sum + row.Delivered, 0), 2)
})

test('empty monthly report covers six calendar months without inventing activity', () => {
  const rows = series([], false, new Date('2026-03-31T12:00:00Z'))
  assert.deepEqual(rows.map(row => row.id), ['2025-10', '2025-11', '2025-12', '2026-01', '2026-02', '2026-03'])
  assert.ok(rows.every(row => !row.Delivered && !row.Open && !row.Cancelled && !row.Revenue))
})

test('ranking groups delivered snapshots by product ID and excludes cancelled lines', () => {
  const items = [
    { productId: 1, status: 'DELIVERED', name: 'Mint', subtotal: 30.1 },
    { productId: 2, status: 'DELIVERED', name: 'Mint', subtotal: 40 },
    { productId: 3, status: 'CANCELLED', name: 'Peas', subtotal: 1000 },
  ]
  const data = bestSellers([{ items }, { items: [{ ...items[0], subtotal: 12.2 }] }])
  assert.deepEqual(data, [
    { id: 1, name: 'Mint', lines: 2, amount: 42.3 },
    { id: 2, name: 'Mint', lines: 1, amount: 40 },
  ])
})

test('order date filters include both local boundaries and allow open ranges',()=>{
  const order = '2026-01-31T18:30:00Z'
  assert.equal(inPeriod(order,'2026-02-01','2026-02-01'),true)
  assert.equal(inPeriod(order,'','2026-01-31'),false)
  assert.equal(inPeriod(order,'2026-02-02',''),false)
  assert.equal(inPeriod(order,'',''),true)
})
