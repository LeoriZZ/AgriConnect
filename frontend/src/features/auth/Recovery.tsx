import { useEffect, useState, type FormEvent } from 'react'
import { ArrowLeft, MailCheck, ShieldCheck } from 'lucide-react'
import { api } from '../../services/api'
import { restore } from '../../services/auth'
import { useAuth } from './AuthContext'
import { PasswordField } from './PasswordField'

const flows = {
  forgot: ['Forgot password?', 'Enter your account email to request a private reset link.', 'Send reset link'],
  resend: ['Verify your email', 'Request a new link for your AgriConnect account.', 'Send verification link'],
  verify: ['Confirm your email', 'Enter the password you chose at registration.', 'Verify email'],
  reset: ['A new password', 'Use 15–128 characters. This signs you out on every device.', 'Update password'],
} as const

export function Recovery({route, token}:{route:string;token:string}) {
  const {update,user} = useAuth()
  const [title,description,action]=flows[route as keyof typeof flows]
  const request=route==='resend'||route==='forgot'
  const [done,setDone]=useState(false)
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  const valid=request||/^[a-zA-Z0-9_-]{43}$/.test(token)
  useEffect(()=>{
    if(token) history.replaceState(null,'','#'+route)
  },[route,token])
  async function submit(e:FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const data=new FormData(e.currentTarget)
    const password=String(data.get('password')||'')
    const confirmation=data.get('confirmation')
    if(route==='reset' && password!==confirmation) return setError('Passwords do not match.')
    setBusy(true)
    setError('')
    try {
      await api('/auth/'+route,'POST',request ? {email:String(data.get('email')).trim()} : {token,password,confirmation})
      setDone(true)
      if(!request && user) update(await restore().catch(()=>null))
    } catch(reason) {setError(reason instanceof Error ? reason.message : 'Try again.')}
    finally {setBusy(false)}
  }
  return <section className="login-page">
    <div className="login-photo"><img src="/harvest.webp" alt="" /><p>Back to the harvest.</p></div>
    <div className="login-main"><form className="login-form" onSubmit={submit}>
      <div className="overline">{request?<MailCheck/>:<ShieldCheck/>} Account security</div>
      {done ? <div aria-live="polite" className="link-result">
        <h1>{request ? 'Check your email' : route==='verify' ? 'Email verified' : 'Password updated'}</h1>
        <p>{request ? 'If your account is eligible, look for a link in your inbox or spam folder. Use the latest link within 30 minutes.' : 'You can continue to AgriConnect.'}</p>
      </div> : <>
        <h1>{title}</h1>
        {valid ? <>
          <p>{description}</p>
          {request ? <label>Email address<input type="email" name="email" autoComplete="email" maxLength={254} defaultValue={user?.email} required /></label>
            : <PasswordField name="password" existing={route==='verify'} label={route==='verify'?'Registration password':'New password'} />}
          {route==='reset' && <PasswordField name="confirmation" label="Confirm password" />}
          {error && <p role="alert">{error}</p>}
          <button className="btn" disabled={busy}>{busy?'Please wait…':action}</button>
        </> : <p role="alert">Open your original email link or request a new one.</p>}
        {!request && <p><a href={route==='verify'?'#resend':'#forgot'}>Request a new link</a></p>}
      </>}
      <p><a className="access-back" href={user?'#account/profile':'#login'}><ArrowLeft size={16}/>{user?'Back to profile':'Back to sign in'}</a></p>
    </form></div>
  </section>
}
