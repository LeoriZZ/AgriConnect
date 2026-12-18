import { useState, type FormEvent } from 'react'
import { ArrowUpRight, Check, CircleAlert, Clock, Send } from 'lucide-react'
import { api } from '../../services/api'
import { Dialog } from '../../components/Dialog'
import { useAuth } from '../auth/AuthContext'
import type { Farm } from './types'
import { Badge, CardTitle, Head, useAction } from './ui'

export function FarmStatus({ farm, compact = false }: { farm: Farm; compact?: boolean }) {
  const approved = farm.verification === 'APPROVED'
  const rejected = farm.verification === 'REJECTED'
  const title = approved ? 'Storefront approved' : rejected ? 'Changes requested' :
    farm.description ? 'Application in review' : 'Complete your storefront'
  const Icon = approved ? Check : rejected ? CircleAlert : Clock
  return <div className="ws-notice" data-state={farm.verification}>
    <Icon size={19} />
    <div><strong>{title}</strong>
      {farm.reason && <small>Review feedback · {farm.reason}</small>}
      {!approved && <small>{rejected || !farm.description ?
        'Submit your farm profile for review to sell on AgriConnect.' : 'While waiting for approval, you can prepare your product catalogue.'}</small>}
    </div>
    {compact && <a className="ws-link" href="#farmer/storefront">Storefront<ArrowUpRight size={15} /></a>}
  </div>
}

export function Storefront({ farm, reload }: { farm: Farm; reload: () => void }) {
  const { user } = useAuth()
  const { busy, run, feedback, clear } = useAction()
  const [pending, setPending] = useState<Record<string, FormDataEntryValue>>()
  const approved = farm.verification === 'APPROVED'
  function submit(data: Record<string, FormDataEntryValue>) {
    run(() => api<Farm>('/me/farm', 'PUT', data), 'Storefront submitted for review.', reload)
  }
  function review(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const data = Object.fromEntries(new FormData(e.currentTarget))
    if (!data.latitude && !data.longitude) { delete data.latitude; delete data.longitude }
    if (approved) setPending(data)
    else submit(data)
  }
  function close() {
    setPending(undefined)
    clear()
  }
  return <>
    <Head title="Storefront" sub="Give shoppers a clear account of where and how you grow.">
      {approved && <a className="ws-btn" href={'#farm/' + farm.slug}>View public farm<ArrowUpRight size={15} /></a>}
    </Head>
    <FarmStatus farm={farm} />
    <form onSubmit={review} className="ws-form ws-card ws-profile-form">
      <CardTitle title="Public profile"><Badge value={farm.verification} /></CardTitle>
      <p>Keep phone numbers, email and private addresses out of your public profile.</p>
      <label>Farm name<input name="farmName" maxLength={100} defaultValue={farm.farmName} required /></label>
      <label>Farm description<textarea name="description" maxLength={1200} defaultValue={farm.description} required rows={4} /></label>
      <label>Specialties<input name="specialties" maxLength={300} defaultValue={farm.specialties} required /></label>
      <div className="ws-fields">
        <label>City<input name="city" maxLength={80} defaultValue={farm.city} required /></label>
        <label>District<input name="district" maxLength={80} defaultValue={farm.district === 'Pending' ? '' : farm.district} required /></label>
        <label>State<input name="state" maxLength={80} defaultValue={farm.state} required /></label>
      </div>
      <label>Public grower name (optional)<input name="publicName" maxLength={80} defaultValue={farm.publicName || ''}/></label>
      <details className="photo-library"><summary>Nearby discovery · optional</summary>
        <p>To share an approximate area, enter both coordinates for a nearby town. We round to one decimal place. Leave both blank to stay off distance searches.</p>
        <div className="ws-fields">
          <label>Public latitude<input type="number" step="any" min="-90" max="90" defaultValue={farm.latitude ?? ''} name="latitude"/></label>
          <label>Public longitude<input type="number" step="any" min="-180" max="180" defaultValue={farm.longitude ?? ''} name="longitude"/></label>
        </div>
      </details>
      <h2>Private details</h2>
      <div className="ws-fields">
        <label>Farm location<input name="location" maxLength={160} defaultValue={farm.location} required /></label>
        <label>Contact preference<select name="contactPreference" defaultValue={farm.contactPreference}>
          <option value="NONE">None</option><option value="EMAIL">Email</option>
          <option value="PHONE" disabled={!user?.phone}>Phone</option>
        </select></label>
      </div>
      {!user?.phone && <p>Add a number in <a href="#account/profile" className="ws-link">My profile</a> for phone contact.</p>}
      {!pending && feedback}
      <div><button className="ws-btn ws-primary" disabled={busy}><Send size={16} />Submit for review</button></div>
    </form>
    {pending && <Dialog title="Resubmit your storefront?" onClose={close} className="ws-modal">
      <div className="ws-stack">
        <p>Submitting changes hides your storefront and products until the new profile is approved.</p>
        {feedback}
        <div className="ws-actions">
          <button className="ws-btn" onClick={close}>Keep editing</button>
          <button className="ws-btn ws-primary" disabled={busy} onClick={() => submit(pending)}>Submit changes</button>
        </div>
      </div>
    </Dialog>}
  </>
}
