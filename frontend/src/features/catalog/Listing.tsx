import { ArrowLeft, ArrowRight, ChevronRight, Sprout } from 'lucide-react'
import type { Page, Product } from '../../types/api'
import { ProductCard } from './ProductCard'

export function Crumbs({ current, parent }: { current: string; parent?: [string, string] }) {
  return <nav className="ag-crumbs" aria-label="Breadcrumb">
    <a href="#home">Home</a>
    {parent && <><ChevronRight size={14} aria-hidden /><a href={parent[0]}>{parent[1]}</a></>}
    <ChevronRight size={14} aria-hidden />
    <span aria-current="page">{current}</span>
  </nav>
}

export function ProductGrid({ products }: { products: Product[] }) {
  return <div className="ag-grid">{products.map(product => <ProductCard key={product.id} product={product} />)}</div>
}

export function NoProduce({ title, description, link = '#shop', label = 'Browse marketplace' }: {
  title: string; description: string; link?: string; label?: string
}) {
  return <div className="ag-none" aria-live="polite">
    <Sprout aria-hidden size={34} />
    <h2>{title}</h2>
    <p>{description}</p>
    <a className="btn secondary" href={link}>{label}<ArrowRight aria-hidden size={17} /></a>
  </div>
}

export function Pages({ result, link }: { result: Page<Product>; link: (page: number) => string }) {
  const { page, total, size } = result
  const count = Math.ceil(total / size)
  if (count < 2) return null
  const start = Math.max(0, Math.min(page - 1, count - 3))
  const indices = Array.from({ length: Math.min(3, count) }, (_, i) => start + i)
  return <nav className="ag-pages" aria-label="Product pages">
    {page > 0 && <a href={link(page - 1)} aria-label="Previous page"><ArrowLeft aria-hidden size={18} /></a>}
    {indices.map(i => <a key={i} href={link(i)} aria-label={`Page ${i + 1} of ${count}`}
      aria-current={i === page ? 'page' : undefined}>{i + 1}</a>)}
    {page + 1 < count && <a href={link(page + 1)} aria-label="Next page"><ArrowRight aria-hidden size={18} /></a>}
  </nav>
}
