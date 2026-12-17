import { useEffect, useSyncExternalStore } from 'react'
import { api } from '../../services/api'
import type { Farm, Page, Product } from '../../types/api'

// There is no public farm index yet. Discover only the farms that have public
// listings, and resolve their display names and approvals through the public API.
type Directory = {
  farms: Farm[]
  previews: Map<string, Product[]>
  loading: boolean
  error: string
}
const empty = { farms: [], previews: new Map<string, Product[]>(), loading: true, error: '' }
let directory: Directory = empty
const subscribers = new Set<() => void>()
let pending = false

function publish(next: Directory) {
  directory = next
  subscribers.forEach(update => update())
}

async function reload() {
  if (pending) return
  pending = true
  publish(empty)
  try {
    const previews = new Map<string, Product[]>()
    for (let page = 0; ; page++) {
      const result = await api<Page<Product>>(`/products?size=50&page=${page}`)
      for (const product of result.items) {
        const samples = previews.get(product.farmer) ?? []
        if (samples.length < 3 && !samples.some(p => p.id === product.id)) samples.push(product)
        previews.set(product.farmer, samples)
      }
      if (!result.items.length || (page + 1) * result.size >= result.total) break
    }
    const slugs = [...previews.keys()]
    const farms: Farm[] = []
    // Limit concurrency and keep other farms accessible if a listing disappears.
    for (let i = 0; i < slugs.length; i += 6) {
      const batch = slugs.slice(i, i + 6).map(slug => api<Farm>('/farmers/' + encodeURIComponent(slug)))
      for (const result of await Promise.allSettled(batch)) {
        if (result.status === 'fulfilled') farms.push(result.value)
      }
    }
    farms.sort((a, b) => a.farmName.localeCompare(b.farmName))
    const error = farms.length === slugs.length ? '' : 'Some farms could not be loaded.'
    publish({ farms, previews, loading: false, error })
  } catch {
    publish({ ...empty, loading: false, error: 'Could not load farms. Please try again.' })
  } finally {
    pending = false
  }
}

function subscribe(update: () => void) {
  subscribers.add(update)
  return () => { subscribers.delete(update) }
}

function snapshot() {
  return directory
}

// Cards, filters and discovery share one request per mounted catalogue view.
let mounted = 0
export function useFarms() {
  const state = useSyncExternalStore(subscribe, snapshot)
  useEffect(() => {
    if (mounted++ === 0) void reload()
    return () => { mounted-- }
  }, [])
  return { ...state, reload }
}
