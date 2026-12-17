export const sorts = {
  NEWEST: 'Newest first',
  PRICE_ASC: 'Price: low to high',
  PRICE_DESC: 'Price: high to low',
  NAME: 'Name A–Z',
}

const filters = ['category', 'farmer', 'minPrice', 'maxPrice', 'available'] as const
export type Filter = typeof filters[number]
type SearchKey = Filter | 'q' | 'sort' | 'page'
type Changes = Partial<Record<SearchKey, string>>

// Keep only recognised search fields in bookmarks. Page size is controlled by the grid.
export function readSearch(params: URLSearchParams) {
  const search = new URLSearchParams()
  for (const key of [...filters, 'q', 'sort', 'page']) {
    const value = params.get(key)?.trim()
    if (value) search.set(key, value)
  }
  if (!Object.hasOwn(sorts, search.get('sort') ?? '')) search.delete('sort')
  if (!/^[1-9]\d{0,5}$/.test(search.get('page') ?? '') || Number(search.get('page')) > 100000) search.delete('page')
  if (!['true', 'false'].includes(search.get('available') ?? '')) search.delete('available')
  return search
}

export function shopLink(search: URLSearchParams, changes: Changes) {
  const next = new URLSearchParams(search)
  next.delete('page')
  for (const [key, value] of Object.entries(changes)) {
    if (value && !(key === 'page' && value === '0')) next.set(key, value)
    else next.delete(key)
  }
  return next.size ? '#shop?' + next : '#shop'
}

export function activeFilters(search: URLSearchParams) {
  return filters.filter(key => search.has(key))
}
