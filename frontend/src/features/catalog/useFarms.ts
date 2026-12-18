import { useEffect, useSyncExternalStore } from 'react'
import { api } from '../../services/api'
import type { Farm, Page, Product } from '../../types/api'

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
    const farms: Farm[] = []
    const result = await api<Page<{farm: Farm; samples: Product[]}>>('/farmers?page=0')
    for (const {farm,samples} of result.items) {
      farms.push(farm)
      previews.set(farm.slug, samples)
    }
    // Larger catalogues need the filter options, not every page of product galleries.
    const options=result.total>result.items.length ? await api<Farm[]>('/farm-options') : farms
    publish({ farms:options, previews, loading: false, error: '' })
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
