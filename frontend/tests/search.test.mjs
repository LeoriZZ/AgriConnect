import { test } from 'node:test'
import assert from 'node:assert/strict'
import { activeFilters, readSearch, shopLink, sorts } from '../src/features/catalog/search.ts'

function read(query) {
  return readSearch(new URLSearchParams(query))
}

test('marketplace bookmarks keep all five filters, including zero and false', () => {
  const params = read('category=fruits&farmer=orchard&sort=PRICE_ASC&minPrice=0&maxPrice=100.20&q=A%26B&page=2&available=false')
  assert.deepEqual(activeFilters(params), ['category', 'farmer', 'minPrice', 'maxPrice', 'available'])
  assert.equal(params.get('available'), 'false')
  assert.equal(params.get('minPrice'), '0')
  assert.equal(params.get('maxPrice'), '100.20')
  assert.equal(params.get('q'), 'A&B')
})

test('new filters and sorting restart pagination without mutating the original URL', () => {
  const current = read('farmer=orchard&category=fruits&q=banana&page=2&available=true')
  for (const sort of Object.keys(sorts)) {
    const link = shopLink(current, { category: '', sort })
    assert.equal(link, '#shop?farmer=orchard&available=true&q=banana&sort=' + sort)
    assert.equal(read(link.split('?')[1]).get('sort'), sort)
  }
  assert.equal(current.get('page'), '2')
  assert.equal(current.get('category'), 'fruits')
})

test('paging keeps the chosen search, sorting and stock selection', () => {
  const current = read('q=carrots&available=true&sort=NAME&page=3')
  assert.equal(shopLink(current, { page: '4' }), '#shop?available=true&q=carrots&sort=NAME&page=4')
  assert.equal(shopLink(current, { page: '0' }), '#shop?available=true&q=carrots&sort=NAME')
  assert.equal(shopLink(read('category=grains&page=4'), { category: '' }), '#shop')
})

test('search text that looks like URL syntax stays inside the query', () => {
  const term = '  rice & mint + 25% #farm?sort=NEWEST  '
  const link = shopLink(read('page=2'), { q: term })
  const resolved = read(link.split('?')[1])
  assert.equal(resolved.get('q'), term.trim())
  assert.equal(resolved.size, 1)
})

test('unrecognised and repeated URL parameters do not change the API contract', () => {
  const params = read('size=500&unknown=1&sort=BAD&available=no&category=fruits&category=vegetables&page=100001')
  assert.equal(params.toString(), 'category=fruits')
  assert.equal(read('sort=constructor').size, 0)
  assert.equal(read('page=100000').get('page'), '100000')
  for (const page of ['0', '-1', '.5', '1e4', 'non-numeric']) {
    assert.equal(read('page=' + page).has('page'), false)
  }
})
