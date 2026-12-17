import { api } from './api'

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

export const restore = () => api<Account | null>('/auth/session')
export const login = (data: Credentials) => api<Account>('/auth/login', 'POST', data)
export const register = (data: Registration) => api<Account>('/auth/register', 'POST', data)
export const logout = () => api<void>('/auth/logout', 'POST')
export const dashboard = (role: Role) => ({ FARMER: 'farmer', ADMIN: 'admin', CUSTOMER: 'account' })[role]
