import { base } from './api'

export type Role = 'CUSTOMER' | 'FARMER' | 'ADMIN'
export type Account = {
  id: number
  fullName: string
  email: string
  phone: string | null
  role: Role
  status: 'ACTIVE' | 'SUSPENDED'
  createdAt: string
}
type Credentials = { email: string; password: string }
type Registration = Credentials & {
  confirmation: string
  role: Exclude<Role, 'ADMIN'>
  phone: string | null
  fullName: string
}

async function request(path: string, options: RequestInit = {}) {
  const response = await fetch(base + '/auth/' + path, {
    credentials: 'include', cache: 'no-store', signal: AbortSignal.timeout(15000), ...options,
  })
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.errors?.[0] ?? problem?.detail ?? 'Account request failed.')
  }
  return response
}

async function post(path: string, data?: Credentials | Registration) {
  const csrf = await (await request('csrf')).json()
  if (typeof csrf.token !== 'string') throw new Error('Refresh the page and try again.')
  return request(path, {
    method: 'POST',
    headers: { 'X-CSRF-TOKEN': csrf.token, 'Content-Type': 'application/json' },
    body: data ? JSON.stringify(data) : null,
  })
}

export async function restore(): Promise<Account | null> {
  const response = await request('session')
  return response.status === 204 ? null : response.json()
}

export async function login(data: Credentials): Promise<Account> {
  return (await post('login', data)).json()
}

export async function register(data: Registration): Promise<void> {
  await post('register', data)
}

export async function logout(): Promise<void> {
  await post('logout')
}
