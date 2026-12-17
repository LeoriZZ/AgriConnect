import test from 'node:test'
import assert from 'node:assert/strict'
import { parseRoute, protectedRoles } from '../src/utils/routes.ts'

test('empty location opens home and filter bookmarks survive refresh', () => {
  assert.equal(parseRoute('').route, 'home')
  const { route, params } = parseRoute('#shop?q=red+onions&category=vegetables&page=2')
  assert.equal(route, 'shop')
  assert.deepEqual(Object.fromEntries(params), { q: 'red onions', category: 'vegetables', page: '2' })
})

test('the public directory and seller workspace have distinct permissions', () => {
  for (const page of ['farmers', 'farm/farm-token', 'shop', 'register/farmer', 'product/6', 'about']) {
    assert.equal(protectedRoles(page), null)
  }
  for (const page of ['farmer', 'farmer/products', 'farmer/storefront', 'farmer/orders', 'farmer/analytics']) {
    assert.deepEqual(protectedRoles(page), ['FARMER'])
  }
})

test('profile and password pages work for each role, purchases stay private', () => {
  for (const page of ['account/profile', 'account/security']) {
    assert.deepEqual(protectedRoles(page), ['FARMER', 'CUSTOMER', 'ADMIN'])
  }
  for (const page of ['cart', 'checkout', 'confirmation/uuid', 'account/addresses', 'account/orders/uuid', 'account/wishlist']) {
    assert.deepEqual(protectedRoles(page), ['CUSTOMER'])
  }
})

test('URL parameters cannot change administrator-only navigation', () => {
  for (const page of ['admin', 'admin/users', 'admin/farmers', 'admin/products']) {
    assert.deepEqual(protectedRoles(parseRoute('#' + page + '?role=FARMER').route), ['ADMIN'])
  }
})
