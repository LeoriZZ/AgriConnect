import { useState, type FormEvent } from 'react'
import { ArrowRight, Search, SlidersHorizontal, X } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import type { Category, Farm, Page, Product } from '../../types/api'
import { money } from '../../utils/format'
import { Crumbs, NoProduce, Pages, ProductGrid } from './Listing'
import { parseRoute } from '../../utils/routes'
import { activeFilters, readSearch, shopLink, sorts, type Filter } from './search'
import { useFarms } from './useFarms'

type FiltersProps = { search: URLSearchParams; categories: Category[]; farms: Farm[] }

function Filters({ search, categories, farms, close }: FiltersProps & { close: () => void }) {
  const [error, setError] = useState('')
  const reset = shopLink(search, { category: '', minPrice: '', maxPrice: '', farmer: '', available: '' })
  function apply(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const values = new FormData(event.currentTarget)
    const get = (name: Filter) => String(values.get(name) ?? '')
    const minPrice = get('minPrice')
    const maxPrice = get('maxPrice')
    if (minPrice && maxPrice && Number(minPrice) > Number(maxPrice)) {
      setError('Minimum price must not exceed maximum price.')
      return
    }
    const changes = { category: get('category'), farmer: get('farmer'), available: get('available'), minPrice, maxPrice }
    location.hash = shopLink(search, changes)
    close()
  }
  return <form className="ag-filters" onSubmit={apply}>
    <fieldset>
      <legend>Category</legend>
      {[{ slug: '', name: 'All categories' }, ...categories].map(({ slug, name }) => <label key={slug}>
        <input type="radio" name="category" value={slug} defaultChecked={(search.get('category') ?? '') === slug} />
        {name}
      </label>)}
    </fieldset>
    <fieldset>
      <legend>Price range (₹)</legend>
      <div className="ag-prices">
        <input name="minPrice" aria-label="Minimum price" type="number" placeholder="Min" inputMode="decimal"
          defaultValue={search.get('minPrice') ?? ''} min={0} max="999999999999.99" step=".01" />
        <span aria-hidden>–</span>
        <input name="maxPrice" aria-label="Maximum price" type="number" placeholder="Max" inputMode="decimal"
          defaultValue={search.get('maxPrice') ?? ''} min={0} max="999999999999.99" step=".01" />
      </div>
      {error && <p role="alert">{error}</p>}
    </fieldset>
    <label>Farmer
      <select name="farmer" key={farms.length} defaultValue={search.get('farmer') ?? ''}>
        <option value="">All farms</option>
        {farms.map(farm => <option key={farm.slug} value={farm.slug}>{farm.farmName}</option>)}
      </select>
    </label>
    <label>Availability
      <select name="available" defaultValue={search.get('available') ?? ''}>
        <option value="">Any availability</option>
        <option value="true">In stock</option>
        <option value="false">Sold out</option>
      </select>
    </label>
    <div className="ag-filter-actions">
      <button className="btn">Apply filters<ArrowRight size={17} aria-hidden /></button>
      {activeFilters(search).length > 0 && <a href={reset} onClick={close}>Clear filters</a>}
    </div>
  </form>
}

function Chips({ search, categories, farms }: FiltersProps) {
  const filters = activeFilters(search)
  if (!filters.length && !search.has('q')) return null
  const names = {
    category: categories.find(item => item.slug === search.get('category'))?.name ?? 'Category',
    farmer: farms.find(item => item.slug === search.get('farmer'))?.farmName ?? 'Farm',
    minPrice: 'From ' + money(Number(search.get('minPrice'))),
    maxPrice: 'Up to ' + money(Number(search.get('maxPrice'))),
    available: search.get('available') === 'true' ? 'In stock' : 'Sold out',
  }
  return <div className="ag-chips">
    {search.has('q') && <a href={shopLink(search, { q: '' })} aria-label="Remove search">
      “{search.get('q')}”<X size={14} aria-hidden /></a>}
    {filters.map(key => <a key={key} aria-label={'Remove filter ' + names[key]}
      href={shopLink(search, { [key]: '' })}>{names[key]}<X size={14} aria-hidden /></a>)}
  </div>
}

export function Shop({ search }: { search: URLSearchParams }) {
  const [open, setOpen] = useState(false)
  const categories = useApi<Category[]>('/categories')
  const directory = useFarms()
  const query = search.toString()
  const { data, loading, error, reload } = useApi<Page<Product>>('/products?size=12' + (query ? '&' + query : ''))
  const applied = activeFilters(search).length
  const options = { search, categories: categories.data ?? [], farms: directory.farms }
  const close = () => setOpen(false)
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const q = String(new FormData(event.currentTarget).get('q')).trim()
    location.hash = shopLink(search, { q })
  }
  return <>
    <Crumbs current="Marketplace" />
    <div className="ag-title">
      <h1>Marketplace</h1>
      <search aria-label="Filter produce"><form className="ag-search" onSubmit={submit}>
        <input type="search" name="q" key={search.get('q') || ''} aria-label="Search by product name" defaultValue={search.get('q') ?? ''}
          maxLength={120} placeholder="Search by product name" />
        <button aria-label="Search" className="icon-button"><Search size={19} aria-hidden /></button>
      </form></search>
    </div>
    <div className="ag-shop">
      <aside aria-label="Product filters">
        <h2><SlidersHorizontal size={18} aria-hidden />Filters</h2>
        <Filters key={query} {...options} close={close} />
      </aside>
      <section aria-label="Marketplace results">
        <div className="ag-shop-bar">
          <button className="btn secondary ag-filter-open" onClick={() => setOpen(true)}>
            <SlidersHorizontal aria-hidden size={17} />Filters{applied > 0 && ' (' + applied + ')'}
          </button>
          <output>{data && <><strong>{data.total}</strong> {data.total === 1 ? 'product' : 'products'}</>}</output>
          <label><span>Sort by</span>
            <select value={search.get('sort') ?? 'NEWEST'} aria-label="Sort products"
              onChange={event => {
                // A rapid sort can arrive after navigation but before React renders the new filters.
                const current = readSearch(parseRoute(location.hash).params)
                location.hash = shopLink(current, { sort: event.target.value })
              }}>
              {Object.entries(sorts).map(([value, label]) => <option value={value} key={value}>{label}</option>)}
            </select>
          </label>
        </div>
        <Chips {...options} />
        {categories.error && <Failure error={categories.error} retry={categories.reload} />}
        {directory.error && <Failure error={directory.error} retry={directory.reload} />}
        {loading && <Skeleton count={6} />}
        {error && <><Failure error={error} retry={reload} /><a className="btn secondary" href="#shop">Reset search</a></>}
        {data && (data.items.length ? <>
          <ProductGrid products={data.items} />
          <Pages result={data} link={i => shopLink(search, { page: String(i) })} />
        </> : search.size ?
          <NoProduce title="No produce here" description="Try a different product name or widen your filters." label="Reset search" /> :
          <NoProduce title="The market is quiet" description="New listings will appear as farms publish their harvests."
            link="#farmers" label="Explore farmers" />)}
      </section>
    </div>
    {open && <Dialog className="ag-filter-drawer" title="Filters" onClose={close}>
      <Filters key={query} {...options} close={close} />
    </Dialog>}
  </>
}
