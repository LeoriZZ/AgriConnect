const defaultBase = import.meta.env.DEV && !import.meta.env.SSR
  ? `http://${location.hostname}:8080/api/v1` : '/api/v1'
export const base = (import.meta.env.VITE_API_BASE_URL || defaultBase).replace(/\/$/, '')

export class ApiError extends Error {
  constructor(message: string, readonly status: number) { super(message) }
}

export async function api<T>(path: string, method: 'GET' | 'POST' | 'PUT' | 'DELETE' = 'GET',
  data?: unknown, signal?: AbortSignal): Promise<T> {
  const headers = new Headers({ Accept: 'application/json' })
  if (method !== 'GET') {
    // The CSRF token rotates when Spring replaces the session. Never persist it.
    const { token } = await api<{ token: string }>('/auth/csrf')
    if (!token) throw new Error('Refresh the page and try again.')
    headers.set('X-CSRF-TOKEN', token)
    if (data !== undefined) headers.set('Content-Type', 'application/json')
  }
  const timeout = AbortSignal.timeout(15000)
  const response = await fetch(base + path, {
    method, headers, credentials: 'include', cache: 'no-store',
    signal: signal ? AbortSignal.any([signal, timeout]) : timeout,
    ...(method !== 'GET' && data !== undefined ? {body: JSON.stringify(data)} : {}),
  }).catch(error => {
    if (signal?.aborted) throw error
    throw new Error('Unable to reach AgriConnect. Check your connection and try again.')
  })
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    if (response.status === 401 && /^\/(me|admin)\//.test(path)) {
      window.dispatchEvent(new Event('agri:expired'))
    }
    const detail = problem?.errors?.[0] ?? problem?.detail
    throw new ApiError(typeof detail === 'string' ? detail : 'We couldn’t complete that request. Please try again.', response.status)
  }
  return response.status === 204 || response.status === 202 ? null as T : response.json()
}
