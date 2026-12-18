import { Follow } from '../agriculture/Discover'
import { MapPin } from 'lucide-react'
import { Failure, Skeleton } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import type { Farm, Page, Product } from '../../types/api'
import { farmRegion, Verification } from './FarmCard'
import { Crumbs, NoProduce, Pages, ProductGrid } from './Listing'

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
      <Follow slug={slug}/>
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
