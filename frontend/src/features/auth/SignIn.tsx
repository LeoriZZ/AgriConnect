import { useState, type FormEvent } from 'react'
import { ArrowRight, Sprout, ShoppingBasket } from 'lucide-react'
import { PasswordField } from './PasswordField'
import { login, register, dashboard } from '../../services/auth'
import { useAuth } from './AuthContext'
import { toast } from '../../components/Feedback'
import './login.css'

export function SignIn({ route, next }: {route:string;next:string}) {
  const { update, user, unavailable } = useAuth()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [created, setCreated] = useState(false)
  const signup = route.startsWith('register')
  const farmer = route === 'register/farmer'
  const query = next ? '?next=' + encodeURIComponent(next) : ''
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const field = (name:string) => String(data.get(name) || '')
    const credentials = { email: field('email').trim(), password: field('password') }
    setBusy(true)
    setError('')
    try {
      if (signup && !created) {
        const confirmation = field('confirmation')
        if (credentials.password !== confirmation) throw new Error('Passwords do not match.')
        if (!field('fullName').trim()) throw new Error('Enter your full name.')
        await register({ ...credentials, fullName: field('fullName').trim(), phone: field('phone').trim() || null,
          confirmation, role: farmer ? 'FARMER' : 'CUSTOMER' })
        setCreated(true)
      }
      const account = await login(credentials)
      update(account)
      const destination = account.role === 'CUSTOMER' && /^(shop|product|farm|farmers|cart|checkout|account|confirmation|home)([/?]|$)/.test(next)
        ? next : dashboard(account.role)
      location.hash = destination
      toast(signup ? 'Your account is ready' : 'Welcome back, ' + account.fullName.split(' ')[0])
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Please try again.')
    } finally { setBusy(false) }
  }
  if (user) return <div className="route-message"><h1>You’re signed in</h1><a className="btn" href={'#' + dashboard(user.role)}>Go to dashboard</a></div>
  return <section className="login-page">
    <div className="login-photo">
      <img src={farmer ? '/harvest.webp' : '/fields.webp'} alt="" />
      <div><Sprout size={36} /><p>{farmer ? 'Give your harvest a home.' : 'A little closer to the land.'}</p></div>
    </div>
    <div className="login-main">
      <form className="login-form" onSubmit={submit}>
        <div className="overline"><Sprout size={17} />AgriConnect</div>
        <h1>{signup ? farmer ? 'Become a seller' : 'Create an account' : 'Welcome back'}</h1>
        <p>{signup ? farmer ? 'Set up your farm profile after registration for review.' : 'Save your favourites and shop directly from growers.' : 'Sign in to your AgriConnect account.'}</p>
        {signup && !created && <>
          <div className="login-options">
            <a aria-current={!farmer ? 'page' : undefined} href={'#register' + query}><ShoppingBasket />Customer</a>
            <a aria-current={farmer ? 'page' : undefined} href={'#register/farmer' + query}><Sprout />Farmer</a>
          </div>
          <label>Full name<input name="fullName" autoComplete="name" required maxLength={100} /></label>
          <label>Phone (optional)<input name="phone" autoComplete="tel" type="tel" pattern="[+]?[0-9]{10,15}" title="Use 10–15 digits, optionally starting with +" /></label>
        </>}
        <label>Email address<input name="email" type="email" autoComplete="username" required maxLength={254} /></label>
        <PasswordField name="password" label="Password" existing={!signup} hint={signup ? 'login-hint' : undefined} />
        {signup && <small id="login-hint">Use 15–128 characters. Spaces are welcome.</small>}
        {signup && !created && <PasswordField name="confirmation" label="Confirm password" hint="login-hint" />}
        {unavailable && <output>Couldn’t restore your session. Check that the API is running.</output>}
        {error && <p role="alert">{created && 'Your account was created. Please sign in. '}{error}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Please wait…' : signup && !created ? 'Create account' : 'Sign in'}<ArrowRight size={18} /></button>
        <p>{signup ? 'Already a member? ' : 'New to AgriConnect? '}<a href={(signup ? '#login' : '#register') + query}>{signup ? 'Sign in' : 'Create an account'}</a></p>
      </form>
    </div>
  </section>
}
