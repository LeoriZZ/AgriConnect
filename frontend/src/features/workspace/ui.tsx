import { useEffect, useRef, useState, type ReactNode } from 'react'
import { ArrowUpRight, ChevronLeft, ChevronRight, CircleAlert, Search, type LucideIcon } from 'lucide-react'
import { toast } from '../../components/Feedback'
import { ProduceImage } from '../../components/ProduceImage'
import type { Product } from '../../types/api'

export function useAction() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function run(action: () => Promise<unknown>, message: string, done: () => void) {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      await action()
      toast(message)
      done()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Please try again.')
    } finally {
      setBusy(false)
    }
  }
  return { busy, run, clear: () => setError(''),
    feedback: error && <p role="alert" className="ws-error"><CircleAlert size={16} />{error}</p> }
}

export function Head({ title, sub, children }: { title: string; sub: string; children?: ReactNode }) {
  return <div className="ws-head ws-row">
    <div><h1>{title}</h1><p>{sub}</p></div>{children}
  </div>
}

export function CardTitle({ title, link, children }: { title: string; link?: string; children?: ReactNode }) {
  return <div className="ws-row ws-cardhead"><h2>{title}</h2>
    {link && <a href={link} className="ws-link">View all<ArrowUpRight size={15} /></a>}
    {children}
  </div>
}

export function Metric({ label, value, icon: Icon, sub, accent = false }: {
  label: string; value: ReactNode; icon: LucideIcon; sub: ReactNode; accent?: boolean
}) {
  return <div className={'ws-card ws-metric' + (accent ? ' ws-accent' : '')}>
    <span><Icon size={17} />{label}</span>
    <strong>{value}</strong><small>{sub}</small>
  </div>
}

export function Empty({ title, icon: Icon, children }: { title: string; icon: LucideIcon; children: ReactNode }) {
  return <div className="ws-empty"><span><Icon size={24} /></span>
    <h3>{title}</h3><p>{children}</p>
  </div>
}

export function label(text: string) {
  const words = text.replaceAll('-', ' ')
  return words.charAt(0).toUpperCase() + words.slice(1).toLowerCase()
}

export function Badge({ value }: { value: string }) {
  return <span className="ws-badge" data-state={value}>{label(value)}</span>
}

export function ProductCell({ product }: { product: Product }) {
  return <div className="ws-item"><ProduceImage product={product} className="ws-thumb" />
    <div><strong>{product.name}</strong><small>#{product.id}</small></div>
  </div>
}

export function SearchBox({ placeholder, set, length = 120 }: {
  placeholder: string; set: (text: string) => void; length?: number
}) {
  const timer = useRef<number | undefined>(undefined)
  useEffect(() => () => clearTimeout(timer.current), [])
  return <label className="ws-search"><Search size={16} /><input type="search" aria-label={placeholder}
    maxLength={length} placeholder={placeholder} onChange={e => {
        const text = e.target.value.trim()
        clearTimeout(timer.current)
        timer.current = window.setTimeout(() => set(text), 250)
      }} /></label>
}

export function Pager({ total, page, size, set }: {
  total: number; page: number; size: number; set: (page: number) => void
}) {
  if (!total && !page) return null
  return <div className="ws-pager ws-row">
    <span>{page * size < total ? (page * size + 1) + '–' + Math.min((page + 1) * size, total) + ' of ' + total : 'No more results'}</span>
    {(total > size || page > 0) && <div>
      <button className="ws-icon" disabled={!page} aria-label="Previous page" onClick={() => set(page - 1)}><ChevronLeft size={17} /></button>
      <span>Page {page + 1}</span>
      <button className="ws-icon" disabled={(page + 1) * size >= total} aria-label="Next page" onClick={() => set(page + 1)}><ChevronRight size={17} /></button>
    </div>}
  </div>
}
