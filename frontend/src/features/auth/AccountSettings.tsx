import { useState, type FormEvent } from 'react'
import { ArrowLeft, ArrowRight, KeyRound, ShieldCheck, UserRound } from 'lucide-react'
import { Failure, Skeleton, toast } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import { api, ApiError } from '../../services/api'
import { dashboard, restore, type Account } from '../../services/auth'
import { date } from '../../utils/format'
import { useAuth } from './AuthContext'
import { PasswordField } from './PasswordField'
import './settings.css'

function ProfileForm({ account }: { account: Account }) {
  const { update } = useAuth()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [name, setName] = useState(account.fullName)
  const [phone, setPhone] = useState(account.phone ?? '')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return
    if (!name.trim()) return setError('Enter your full name.')
    setBusy(true)
    setError('')
    try {
      const saved = await api<Account>('/me/profile', 'PUT', { fullName: name.trim(), phone: phone.trim() || null })
      setName(saved.fullName)
      setPhone(saved.phone ?? '')
      update(saved)
      toast('Profile updated.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Unable to save your profile.')
    } finally {
      setBusy(false)
    }
  }

  return <form onSubmit={submit}>
    <div className="settings-intro">
      <UserRound size={22} />
      <div><strong>{account.email}</strong><p>Member since {date(account.createdAt)}</p>{account.emailVerified ? <small>Email verified</small> : <a href="#resend">Verify email</a>}</div>
    </div>
    <label>Full name<input name="fullName" autoComplete="name" maxLength={100} value={name}
      onChange={event => setName(event.target.value)} required disabled={busy} /></label>
    <label>Phone number (optional)
      <input type="tel" name="phone" autoComplete="tel" pattern="[+]?[0-9]{10,15}" value={phone} maxLength={16}
        onChange={event => setPhone(event.target.value)} title="Enter 10 to 15 digits with an optional plus sign."
        disabled={busy} />
      <small>Use 10–15 digits, including the country code if needed.</small>
    </label>
    {error && <p role="alert">{error}</p>}
    <button className="btn" disabled={busy}>{busy ? 'Saving…' : 'Save changes'}</button>
  </form>
}

function Profile() {
  const { data, error, reload } = useApi<Account>('/me/profile')
  return error ? <Failure error={error} retry={reload} /> : data ? <ProfileForm account={data} /> : <Skeleton />
}

function PasswordForm() {
  const { user, update } = useAuth()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return
    const fields = new FormData(event.currentTarget)
    const currentPassword = String(fields.get('currentPassword') ?? '')
    const password = String(fields.get('password') ?? '')
    const confirmation = String(fields.get('confirmation') ?? '')
    if (!password.trim() || Array.from(password).length < 15) return setError('Use a passphrase with at least 15 characters.')
    if (password !== confirmation) return setError('The new passwords don’t match.')
    if (password === currentPassword) return setError('Choose a different password.')
    setBusy(true)
    setError('')
    try {
      await api<void>('/auth/password', 'PUT', { currentPassword, password, confirmation })
      update(null)
      location.hash = 'login'
      toast('Password updated. Sign in again with your new password.')
    } catch (reason) {
      if (reason instanceof ApiError && reason.status === 401) {
        // The same status also signals an expired session. Do not treat it as a failed password check.
        const active = await restore().catch(() => undefined)
        if (active === null || (active && active.id !== user?.id)) window.dispatchEvent(new Event('agri:expired'))
        else setError(active ? 'Check your current password and try again.' : 'Couldn’t check your session. Try again.')
      } else setError(reason instanceof Error ? reason.message : 'Unable to update your password.')
    } finally {
      setBusy(false)
    }
  }

  return <form onSubmit={submit}>
    <div className="settings-intro">
      <ShieldCheck size={23} /><div><strong>Change password</strong><p>Changing your password signs you out on every device.</p></div>
    </div>
    <input type="hidden" name="email" autoComplete="username" value={user?.email ?? ''} />
    <PasswordField name="currentPassword" label="Current password" existing />
    <PasswordField name="password" label="New password" hint="settings-hint" />
    <small id="settings-hint">Use 15–128 characters. A unique passphrase works well.</small>
    <PasswordField name="confirmation" label="Confirm new password" hint="settings-hint" />
    {error && <p role="alert">{error}</p>}
    <button className="btn" disabled={busy}><KeyRound size={17} /> {busy ? 'Updating…' : 'Update password'}</button>
  </form>
}

export function AccountSettings({ security }: { security: boolean }) {
  const { user } = useAuth()
  const ownPage = user && user.role !== 'CUSTOMER'
  return <section className={'account-settings' + (ownPage ? ' settings-page' : '')}>
    {ownPage && <nav aria-label="Account settings">
      <a href={'#' + dashboard(user.role)}><ArrowLeft size={16} /> Dashboard</a>
      <a href={security ? '#account/profile' : '#account/security'}>{security ? 'Personal profile' : 'Security'} <ArrowRight size={16} /></a>
    </nav>}
    <h1>{security ? 'Account security' : 'Personal profile'}</h1>
    {security ? <PasswordForm /> : <Profile />}
  </section>
}
