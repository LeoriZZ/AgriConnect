import { memo, lazy, Suspense, useEffect, useState } from 'react'
import { Leaf, ArrowRight } from 'lucide-react'
import { HomePage, About } from './pages/HomePage'
import { SiteLayout } from './layouts/SiteLayout'
import { ProtectedRoute, useAuth } from './features/auth/AuthContext'
import { SignIn } from './features/auth/SignIn'
import { AccountSettings } from './features/auth/AccountSettings'
import { useApi } from './hooks/useApi'
import { ShopProvider } from './hooks/useShop'
import { Skeleton } from './components/Feedback'
import { dashboard } from './services/auth'
import { parseRoute, protectedRoles } from './utils/routes'

const Recovery = lazy(() => import('./features/auth/Recovery').then(module=>({default:module.Recovery})))
const Workspace = lazy(() => import('./features/workspace/Workspace').then(module => ({ default: module.Workspace })))
const Buyer = lazy(() => import('./features/buyer/Buyer').then(module => ({ default: module.Buyer })))
const Catalog = lazy(() => import('./features/catalog/Catalog').then(module => ({ default: module.Catalog })))

function Message({ kind, next }: {kind:string; next?:string | undefined}) {
  const { user } = useAuth()
  const details = kind === 'expired' ? ['Your session has ended', 'Please sign in again to continue.']
    : kind === 'denied' ? ['Access denied', 'This page is only available to another account type.']
      : ['Page not found', 'Try the marketplace to find fresh produce.']
  return <div className="route-message">
    <Leaf size={38} color="var(--green)" /><h1>{details[0]}</h1><p>{details[1]}</p>
    {kind === 'expired' ? <a className="btn" href={next?'#login?next='+encodeURIComponent(next):'#login'}>Sign in</a>
      : user ? <a className="btn" href={'#' + dashboard(user.role)}>My dashboard</a>
        : <a className="btn" href="#shop">Shop produce <ArrowRight size={17} /></a>}
  </div>
}

const Page = memo(function Page({hash}: {hash:string}) {
  const {root,route,params} = parseRoute(hash)
  const roles = protectedRoles(route)
  if (route === 'home') return <HomePage />
  if (route === 'about') return <About />
  if (['shop','farm','farmers','product','compare','seasons'].includes(root)) return <Catalog route={route} params={params} />
  if (['forgot','resend','verify','reset'].includes(route)) return <Recovery key={hash} route={route} token={params.get('token') || ''} />
  if (['register','login','register/farmer'].includes(route)) return <SignIn route={route} next={params.get('next') || ''} />
  if (!roles) return <Message kind={root} next={params.get('next') || undefined} />
  return <ProtectedRoute roles={[...roles]} fallback={<SignIn route="login" next={hash.slice(1)} />} denied={<Message kind="denied" />}>
    {user => user.role === 'CUSTOMER' ? <Buyer route={route} />
      : root === 'account' ? <div className="wrap py-12 max-w-3xl">
        <AccountSettings security={route === 'account/security'} />
      </div> : <Workspace route={route} />}
  </ProtectedRoute>
})

export function App() {
  const environment = useApi<{lab:boolean;preview:boolean}>('/environment')
  const [hash,setHash] = useState(location.hash)
  const {route,params} = parseRoute(hash)
  const page = params.get('page')
  const {user} = useAuth()
  useEffect(() => {
    function change() {
      setHash(location.hash)
      const target = parseRoute(location.hash)
      if (target.route !== route || target.params.get('page') !== page) {
        window.scrollTo(0,0)
        document.getElementById('content')?.focus({preventScroll:true})
      }
    }
    window.addEventListener('hashchange', change)
    return () => window.removeEventListener('hashchange', change)
  }, [route,page])
  useEffect(() => {
    const part = route.split('/').filter(s => /^[a-z]+$/.test(s)).pop() || 'Home'
    document.title = (route === 'home' ? 'Local produce from Karnataka' : part.charAt(0).toUpperCase()+part.slice(1)) + ' | AgriConnect'
  }, [route])
  return <ShopProvider key={user?.id ?? 'guest'}>
    <div className="lab-strip">{environment.data?.lab ? 'Local demo · Fictional farms and products · No payments'
      : environment.data?.preview ? 'Read-only preview · Fictional farms and products'
        : 'AgriConnect · Local produce from Karnataka'}</div>
    <SiteLayout route={route} query={params.get('q') || ''}>
      <Suspense fallback={<div className="wrap"><Skeleton count={4} /></div>}><Page key={route} hash={hash} /></Suspense>
    </SiteLayout>
  </ShopProvider>
}
