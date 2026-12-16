import { useEffect, useState, type ReactNode } from 'react'
import { MapPin, RefreshCw } from 'lucide-react'
import { Brand } from '../components/Brand'
import { AccountMenu } from '../features/auth/AccountMenu'
import { useResource } from '../hooks/useResource'
import { getHealth } from '../services/api'

const pages = [['#home', 'Home'], ['#produce', 'Produce'], ['#about', 'About us']] as const

export function SiteLayout({ children }: { children: ReactNode }) {
  const [current, setCurrent] = useState(location.hash || '#home')
  const { state, retry } = useResource(getHealth)
  useEffect(() => {
    const update = () => setCurrent(location.hash || '#home')
    window.addEventListener('hashchange', update)
    return () => window.removeEventListener('hashchange', update)
  }, [])

  return (
    <div className="frame" id="home">
      <a className="skip" href="#main">Skip to content</a>
      <header>
        <Brand />
        <nav aria-label="Main">
          {pages.map(([hash, label]) =>
            <a key={hash} href={hash} aria-current={hash === current ? 'location' : undefined}>{label}</a>)}
        </nav>
        <div className="location">
          <span className="hidden items-center gap-1 xl:flex"><MapPin size={18} aria-hidden /> Karnataka, India</span>
          <AccountMenu route={current} />
        </div>
      </header>
      <main id="main">{children}</main>
      <footer className="flex flex-wrap items-center justify-between gap-4">
        <Brand />
        <div role="status" className="flex items-center gap-2 text-sm">
          <span className={state.phase === 'ready' ? 'dot bg-green' : 'dot bg-gold'} />
          {state.phase === 'ready' ? 'Service online' : state.phase === 'loading' ? 'Checking service…' : 'Service unavailable'}
          <button className="icon-button" onClick={retry} disabled={state.phase === 'loading'}
            aria-label="Check service again"><RefreshCw size={16} /></button>
        </div>
      </footer>
    </div>
  )
}
