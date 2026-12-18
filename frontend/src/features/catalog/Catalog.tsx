import { Seasons } from '../agriculture/Seasons'
import { Compare } from '../agriculture/Origin'
import { Discover } from '../agriculture/Discover'
import { Storefront } from './Farms'
import { NoProduce } from './Listing'
import { ProductDetail } from './ProductDetail'
import { Shop } from './Shop'
import { readSearch } from './search'
import './catalog.css'

export function Catalog({ route, params }: { route: string; params: URLSearchParams }) {
  const search = readSearch(params)
  let page
  if (route === 'shop') page = <Shop search={search} />
  else if (route === 'farmers') page = <Discover />
  else if (route === 'seasons') page = <Seasons />
  else if (/^compare\/[1-9]\d{0,18}$/.test(route)) page=<Compare id={route.slice(8)}/>
  else if (/^farm\/[a-z0-9-]{1,64}$/.test(route)) {
    page = <Storefront key={route} slug={route.slice(5)} page={search.get('page') ?? '0'} />
  } else if (/^product\/[1-9]\d{0,18}$/.test(route)) {
    page = <ProductDetail key={route} id={route.slice(8)} />
  } else page = <NoProduce title="Page unavailable" description="Find the latest listings in the marketplace." />
  return <div className="ag-catalog wrap">{page}</div>
}
