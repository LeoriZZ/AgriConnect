import type { Category, Health } from '../types/api'

const defaultBase = import.meta.env.DEV ? `http://${location.hostname}:8080/api/v1` : '/api/v1'
export const base = (import.meta.env.VITE_API_BASE_URL || defaultBase).replace(/\/$/, '')

async function get(path: string, signal: AbortSignal): Promise<unknown> {
  const response = await fetch(base + path, {
    credentials: 'include',
    headers: { Accept: 'application/json' },
    signal: AbortSignal.any([signal, AbortSignal.timeout(10_000)]),
  })
  if (!response.ok) throw new Error('API returned ' + response.status)
  return response.json()
}

export async function getHealth(signal: AbortSignal): Promise<Health> {
  const result = await get('/health', signal)
  if (!result || typeof result !== 'object' || !('status' in result) || result.status !== 'UP') {
    throw new Error('Service unavailable')
  }
  return { status: result.status }
}

function isCategory(item: unknown): item is Category {
  return typeof item === 'object' && item !== null &&
    'name' in item && typeof item.name === 'string' &&
    'slug' in item && typeof item.slug === 'string'
}

export async function getCategories(signal: AbortSignal): Promise<Category[]> {
  const result = await get('/categories', signal)
  if (!Array.isArray(result) || !result.every(isCategory)) {
    throw new Error('Invalid category response')
  }
  return result
}
