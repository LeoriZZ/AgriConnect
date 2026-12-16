import { useState, type FormEvent } from 'react'
import { Dialog } from '../../components/Dialog'
import { login, logout, register, type Role } from '../../services/auth'
import { ProtectedRoute, useAuth } from './AuthContext'

const labels: Record<Role, string> = {
  ADMIN: 'Administration', FARMER: 'My farm', CUSTOMER: 'My account',
}

function AccountForm({ signup }: { signup: boolean }) {
  const { update, unavailable } = useAuth()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const field = (name: string) => String(data.get(name) ?? '')
    const credentials = { email: field('email').trim(), password: field('password') }
    setError('')
    setBusy(true)
    try {
      if (signup) {
        const confirmation = field('confirmation')
        if (credentials.password !== confirmation) throw new Error('Passwords do not match.')
        await register({ ...credentials, confirmation, fullName: field('fullName').trim(),
          phone: field('phone').trim() || null, role: field('role') === 'FARMER' ? 'FARMER' : 'CUSTOMER' })
      }
      update(await login(credentials))
      location.hash = 'account'
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Please try again.')
    } finally { setBusy(false) }
  }

  return <form className="account-form" onSubmit={submit}>
    {signup && <>
      <label>Full name<input name="fullName" autoComplete="name" maxLength={100} required /></label>
      <label>Account type<select name="role"><option value="CUSTOMER">Customer</option>
        <option value="FARMER">Farmer</option></select></label>
      <label>Phone (optional)<input name="phone" type="tel" autoComplete="tel" pattern="[+]?[0-9]{10,15}" /></label>
    </>}
    <label>Email<input name="email" type="email" autoComplete="username" maxLength={254} required /></label>
    <label>Password<input name="password" type="password" autoComplete={signup ? 'new-password' : 'current-password'}
      minLength={signup ? 15 : 1} maxLength={128} required /></label>
    {signup && <>
      <small>Use 15–128 characters. A passphrase works well.</small>
      <label>Confirm password<input name="confirmation" type="password" autoComplete="new-password" required /></label>
    </>}
    {unavailable && <span role="status">We couldn’t restore your previous session.</span>}
    {error && <span role="alert">{error}</span>}
    <button className="action" disabled={busy}>{busy ? 'Please wait…' : signup ? 'Create account' : 'Sign in'}</button>
    <a className="underline" href={signup ? '#login' : '#register'}>
      {signup ? 'Already registered? Sign in' : 'Create an account'}
    </a>
  </form>
}

export function AccountMenu({ route }: { route: string }) {
  const { user, update, loading } = useAuth()
  const [error, setError] = useState('')
  const signup = route === '#register'
  const title = user ? labels[user.role] : signup ? 'Create account' : 'Sign in'
  async function signOut() {
    try {
      await logout()
      update(null)
      location.hash = 'home'
      setError('')
    } catch { setError('Unable to sign out. Refresh and try again.') }
  }
  return <>
    <a className="action" href={user ? '#account' : '#login'}>{loading ? 'Account' : user ? labels[user.role] : 'Sign in'}</a>
    {['#login', '#register', '#account'].includes(route) &&
      <Dialog title={title} onClose={() => { location.hash = 'home' }}>
        <ProtectedRoute fallback={<AccountForm key={route} signup={signup} />}>
          {account => <div className="grid gap-4">
            <p>{account.fullName}<br />{account.email}</p>
            <span>{account.role} · {account.status}</span>
            {error && <span role="alert">{error}</span>}
            <button className="action" onClick={signOut}>Sign out</button>
          </div>}
        </ProtectedRoute>
      </Dialog>}
  </>
}
