import { useState } from 'react'
import { MapPin, Search, Sprout } from 'lucide-react'
import { Failure, Skeleton } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import type { Farm, Page, Product } from '../../types/api'
import { useAuth } from '../auth/AuthContext'
import { FarmCard, farmRegion, Verification } from './FarmCard'
import { Crumbs, NoProduce, Pages, ProductGrid } from './Listing'
import { useFarms } from './useFarms'

export function Farmers() {
  const { user } = useAuth()
  const { farms, loading, error, reload } = useFarms()
  const [text, setText] = useState('')
  const query = text.toLowerCase().trim()
  const filtered = farms.filter(f => [f.farmName, farmRegion(f), f.specialties].join(' ').toLowerCase().includes(query))
  return <>
    <Crumbs current="Farmers" />
    <div className="ag-title">
      <h1>Meet the farmers</h1>
      <label className="ag-search"><Search aria-hidden size={19} />
        <input aria-label="Search farms" type="search" placeholder="Farm, region or specialty" value={text}
          onChange={event => setText(event.target.value)} />
      </label>
    </div>
    {loading && <Skeleton count={3} />}
    {error && <Failure error={error} retry={reload} />}
    {filtered.length > 0 && <div className="ag-farms">
      {filtered.map(farm => <FarmCard farm={farm} key={farm.slug} />)}
    </div>}
    {!loading && !error && !filtered.length && (query ?
      <div className="ag-none" aria-live="polite"><Sprout aria-hidden size={34} /><h2>No matching farms</h2>
        <button className="btn secondary" onClick={() => setText('')}>Clear search</button></div> :
      <NoProduce title="No farms listed yet" description="Farms appear here once their first listing goes live."
        label={!user ? 'Register your farm' : user.role === 'FARMER' ? 'My farm' : 'Back home'}
        link={!user ? '#register/farmer' : user.role === 'FARMER' ? '#farmer' : '#home'} />)}
  </>
}

export function Storefront({ slug, page }: { slug: string; page: string }) {
  const path = '/farmers/' + slug
  const { data: farm, loading, error, reload } = useApi<Farm>(path)
  const products = useApi<Page<Product>>(path + '/products?size=12&page=' + page)
  if (loading) return <Skeleton count={3} />
  if (!farm) return <><Crumbs current="Farm" parent={['#farmers', 'Farmers']} />
    <h1>Farm unavailable</h1><Failure error={error} retry={reload} /></>
  const url = '#farm/' + slug
  return <>
    <Crumbs current={farm.farmName} parent={['#farmers', 'Farmers']} />
    <section className="ag-farm-banner">
      <Verification farm={farm} />
      <h1>{farm.farmName}</h1>
      <p><MapPin size={18} aria-hidden />{farmRegion(farm)}</p>
    </section>
    {(farm.description || farm.specialties) && <section className="ag-farm-info" aria-label="About the farm">
      {farm.description && <div><h2>About the farm</h2><p>{farm.description}</p></div>}
      {farm.specialties && <div><h2>Specialties</h2><p>{farm.specialties}</p></div>}
    </section>}
    <div className="ag-section-title"><h2>Farm produce</h2>
      {products.data && <span>{products.data.total} {products.data.total === 1 ? 'product' : 'products'}</span>}
    </div>
    {products.loading && <Skeleton count={4} />}
    {products.error && <Failure error={products.error} retry={products.reload} />}
    {products.data && (products.data.items.length > 0 ? <>
      <ProductGrid products={products.data.items} />
      <Pages result={products.data} link={i => url + '?page=' + i} />
    </> : products.data.total > 0 ?
      <NoProduce title="Page unavailable" description="This farm’s listings have changed." label="First page" link={url} /> :
      <NoProduce title="No listings yet" description="Explore other farms while you wait for this farm’s next harvest." />)}
  </>
}
