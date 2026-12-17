import { ArrowRight, Sprout, Tractor, MapPinned, HandCoins, PackageCheck, ShoppingBasket, Route, Store, type LucideIcon } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { CategoryPhoto } from '../components/ProduceImage'
import { Skeleton, Failure } from '../components/Feedback'
import { useApi } from '../hooks/useApi'
import { useAuth } from '../features/auth/AuthContext'
import { useFarms } from '../features/catalog/useFarms'
import { FarmCard } from '../features/catalog/FarmCard'
import { ProductCard } from '../features/catalog/ProductCard'
import type { Category, Page, Product } from '../types/api'
import './home.css'

const values: [LucideIcon, string, string][] = [
  [Tractor, 'Direct from farms', 'Buy straight from growers'],
  [Sprout, 'Harvest dates', 'Know when it was picked'],
  [HandCoins, 'Farmer pricing', 'Pay the listed price'],
  [MapPinned, 'Local roots', 'Discover Karnataka farms'],
]
function FarmSeal() {
  return <svg className="farm-seal" viewBox="0 0 130 130" aria-hidden>
    <defs><path id="letter-ring" d="M65 65m-48 0a48 48 0 1 1 96 0a48 48 0 1 1-96 0" /></defs>
    <circle cx="65" cy="65" r="63" fill="#fcf8e7"/>
    <g fill="none" stroke="currentColor"><circle cx="65" cy="65" r="59" /><circle cx="65" cy="65" r="40" opacity=".55" /></g>
    <text fill="currentColor"><textPath href="#letter-ring" textLength="301" startOffset="0%">FARM TO TABLE · AGRICONNECT · </textPath></text>
    <path d="M35 71q15-7 31-1t27 9M41 78q17-6 44 9M50 86q9-2 23 6M73 70Q86 62 95 64M85 72l10-2" fill="none" stroke="currentColor" strokeWidth="3.3" strokeLinecap="round"/>
    <path fill="#dda23e" d="M49 61a16 16 0 0 1 32 0z"/>
    <path d="M65 37v4m-11-1 2 4m-11 3 4 3m-9 7 4 1m42 0 4-1m-9-7 4-3m-11-3 2-4" stroke="#c78b2a" strokeWidth="2.4" strokeLinecap="round"/>
  </svg>
}

function Hero() {
  return <>
    <section className="harvest-hero" aria-labelledby="headline">
      <div className="harvest-art"><img src="/hero.webp" fetchPriority="high" width="1536" height="1024"
        alt="Basket of vine tomatoes, greens and carrots with fresh pomegranate and onions" /></div>
      <div className="wrap hero-inner">
        <motion.div className="hero-copy" initial={{ opacity: 0.7, y: 9 }} animate={{opacity:1,y:0}} transition={{duration:.45}}>
          <p className="overline"><Sprout size={19} strokeWidth={2} />Karnataka’s farm marketplace</p>
          <h1 id="headline">From our farms,<br/><em>to your doorstep.</em></h1>
          <p className="hero-description">Shop fresh, seasonal produce directly from local farmers across Karnataka.</p>
          <div className="hero-buttons">
            <a className="btn" href="#shop">Shop produce <ArrowRight size={20} /></a>
            <a className="btn secondary" href="#farmers"><Tractor size={20} />Explore farmers</a>
          </div>
        </motion.div>
        <FarmSeal />
      </div>
    </section>
    <div className="wrap harvest-benefits">
      {values.map(([Icon,title,body]) => <div key={title}>
        <span><Icon aria-hidden strokeWidth={1.65} /></span>
        <div><h3>{title}</h3><p>{body}</p></div>
      </div>)}
    </div>
  </>
}

function SectionTitle({title,url,label}: {title:string;url:string;label:string}) {
  return <div className="harvest-title"><h2>{title}</h2><a href={url}>{label}<ArrowRight size={18} /></a></div>
}

function Categories() {
  const {data,error,reload,loading} = useApi<Category[]>('/categories')
  return <section className="wrap harvest-row categories-row">
    <SectionTitle title="Shop by category" url="#shop" label="View all produce" />
    {loading ? <Skeleton /> : error ? <Failure error={error} retry={reload} />
      : <div className="harvest-categories" style={{'--columns': Math.min(6,data?.length || 1)} as React.CSSProperties}>
        {data?.map(c => <a key={c.slug} href={'#shop?category=' + encodeURIComponent(c.slug)}>
          <div><CategoryPhoto slug={c.slug} /></div><span>{c.name} <ArrowRight size={16} /></span>
        </a>)}
      </div>}
  </section>
}

function Highlights() {
  const {data,loading,error,reload} = useApi<Page<Product>>('/products?size=24&available=true')
  const {farms,loading:pending,error:issue,reload:retry} = useFarms()
  const products = data?.items ?? []
  // Harvest dates are a listing attribute. Only include this month's actual harvests.
  const [month] = useState(() => new Intl.DateTimeFormat('sv-SE', {
    year:'numeric', month:'2-digit', timeZone:'Asia/Kolkata',
  }).format(new Date()))
  const seasonal = products.slice(4).filter(p => p.harvestDate?.startsWith(month))
    .sort((a,b) => b.harvestDate.localeCompare(a.harvestDate)).slice(0,4)
  return <>
    <section className="wrap harvest-row">
      <SectionTitle title="Featured produce" url="#shop?available=true" label="Visit marketplace" />
      {loading ? <Skeleton count={2} /> : error ? <Failure error={error} retry={reload} />
        : products.length ? <div className="highlight-grid">
          {products.slice(0,4).map(product => <ProductCard key={product.id} product={product} />)}
        </div> : <div className="harvest-empty"><ShoppingBasket size={32}/><div><h3>Waiting for the next harvest</h3>
          <p>Available produce will appear here as farmers publish their listings.</p></div></div>}
    </section>
    {seasonal.length > 0 && <section className="seasonal"><div className="wrap">
      <p className="overline"><Sprout size={18} />Seasonal selection</p>
      <SectionTitle title="Harvested this month" url="#shop" label="Browse all" />
      <div className="highlight-grid">{seasonal.map(product => <ProductCard key={product.id} product={product} />)}</div>
    </div></section>}
    {(pending || issue || farms.length > 0) && <section className="wrap harvest-row">
      <SectionTitle title="Meet the growers" url="#farmers" label="All farms" />
      {pending && <Skeleton />}
      {issue && <Failure error={issue} retry={retry} />}
      <div className="highlight-farms">{farms.slice(0,3).map(f => <FarmCard key={f.slug} farm={f} />)}</div>
    </section>}
  </>
}

export function About({ embedded = false }: { embedded?: boolean }) {
  const {user} = useAuth()
  const Title = embedded ? 'h2' : 'h1'
  return <section className="farm-story wrap">
    <img src="/harvest.webp" loading="lazy" width="1536" height="1024" alt="Illustration of a grower standing among vegetable rows with a crate of tomatoes" />
    <div>
      <span className="overline"><Sprout size={18} />How it works</span>
      <Title>Follow your food <em>from farm to door.</em></Title>
      <p><Store />Explore a farm’s location, specialties and produce.</p>
      <p><ShoppingBasket />Compare prices, units and harvest dates before you order.</p>
      <p><Route />Choose a delivery address and review items by farm.</p>
      <p><PackageCheck />Follow each grower’s progress in your order history.</p>
      <a href="#farmers" className="btn">Discover farms <ArrowRight size={18} /></a>
    </div>
    {!user && <aside><div><h2>Growing something good?</h2><p>Introduce your farm and list your harvest on AgriConnect.</p></div>
      <a className="btn" href="#register/farmer">Register as a farmer <ArrowRight size={17}/></a></aside>}
  </section>
}

export function HomePage() {
  return <><Hero /><Categories /><Highlights /><About embedded /></>
}
