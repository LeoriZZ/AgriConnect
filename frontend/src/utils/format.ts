import type { Unit } from '../types/api'

const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 0, maximumFractionDigits: 2 })
const paise = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 2 })
const day = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'Asia/Kolkata' })

export const money = (value: number) => (Number.isInteger(value) ? rupees : paise).format(value)
export const unit = (value: Unit) => value.toLowerCase()
export const date = (value: string) => day.format(new Date(value))
export const farmName = (slug: string) => /^farm-[a-f0-9-]{32,}$/i.test(slug)
  ? 'Farm partner' : slug.replaceAll('-', ' ').replace(/\b\w/g, c => c.toUpperCase())
