import { useState, type FormEvent } from 'react'
import { Check, MapPin, Pencil, Plus, Trash2 } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton, toast } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import type { Address } from '../../types/api'
import { useAuth } from '../auth/AuthContext'
import { Delivery, Empty } from './BuyerUI'
import { addresses, failureMessage, makePrimary, removeAddress, saveAddress } from './purchases'

type Changes = { onClose: () => void; onSaved: (id: number) => void }

function AddressEditor({ saved, onClose, onSaved }: Changes & { saved: Address | null }) {
  const { user } = useAuth()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const values = saved?.address

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return
    setError('')
    const form = new FormData(event.currentTarget)
    const field = (key: string) => String(form.get(key) ?? '').trim()
    const address = {
      recipient: field('recipient'), line1: field('line1'), city: field('city'), state: field('state'), pin: field('pin'),
    }
    if (Object.values(address).some(value => !value)) return setError('Complete every address field.')
    setBusy(true)
    try {
      const result = await saveAddress(address, saved?.id)
      onSaved(result.id)
      toast('Address saved.')
    } catch (reason) {
      setError(failureMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  return <Dialog title={saved ? 'Edit address' : 'New delivery address'} onClose={() => { if (!busy) onClose() }}>
    <form className="by-form" onSubmit={submit}>
      <label>Recipient name<input name="recipient" autoComplete="name" maxLength={100}
        defaultValue={values?.recipient ?? user?.fullName} required /></label>
      <label>House number, street and area<input name="line1" autoComplete="shipping address-line1"
        defaultValue={values?.line1} maxLength={180} required /></label>
      <div>
        <label>City<input name="city" autoComplete="shipping address-level2"
          defaultValue={values?.city} maxLength={80} required /></label>
        <label>State<input name="state" autoComplete="shipping address-level1"
          defaultValue={values?.state} maxLength={80} required /></label>
      </div>
      <label>PIN code<input name="pin" autoComplete="shipping postal-code" pattern="[1-9][0-9]{5}"
        inputMode="numeric" title="Enter a six-digit PIN code starting with 1 to 9." maxLength={6}
        defaultValue={values?.pin} required /></label>
      {error && <p role="alert" className="by-error">{error}</p>}
      <button className="btn" disabled={busy}>{busy ? 'Saving…' : 'Save address'}</button>
    </form>
  </Dialog>
}

type BookProps = {
  entries: Address[]
  selected?: number | undefined
  onSelect?: (id: number) => void
  reload: () => void
  disabled?: boolean
}

export function AddressBook({ entries, selected, onSelect, reload, disabled }: BookProps) {
  const [edit, setEdit] = useState<Address | null>()
  const [remove, setRemove] = useState<Address | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function change(id: number, action: 'remove' | 'default') {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      if (action === 'remove') await removeAddress(id)
      else await makePrimary(id)
      setRemove(null)
      reload()
      toast(action === 'remove' ? 'Address removed.' : 'Default address updated.')
    } catch (reason) {
      setError(failureMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  return <>
    <div className="by-bar">
      <h2 className="by-subhead">{onSelect ? 'Delivery address' : 'Saved addresses'}</h2>
      <button type="button" className="by-link" disabled={busy || disabled} onClick={() => setEdit(null)}>
        <Plus size={17} /> Add address
      </button>
    </div>
    {!entries.length && <Empty icon={MapPin} title="Where should your order go?">
      Add a delivery address to use at checkout.
    </Empty>}
    <div className="by-book" role={onSelect ? 'radiogroup' : 'group'} aria-label="Saved delivery addresses">
      {entries.map(item => {
        const content = <>
          <Delivery address={item.address} />
          {item.primary && <span className="by-tag"><Check size={13} /> Default</span>}
        </>
        return <div key={item.id} className={'by-entry' + (selected === item.id ? ' is-selected' : '')}>
          {onSelect ? <label>
            <input type="radio" name="delivery" checked={selected === item.id} disabled={disabled}
              onChange={() => onSelect(item.id)} />{content}
          </label> : <div>{content}</div>}
          <div className="by-address-actions">
            {!onSelect && !item.primary &&
              <button type="button" disabled={busy} className="by-link" onClick={() => change(item.id, 'default')}>Set default</button>}
            <button type="button" className="icon-button" aria-label={'Edit address at ' + item.address.line1}
              disabled={busy || disabled} onClick={() => setEdit(item)}><Pencil size={16} /></button>
            {!onSelect && <button type="button" className="icon-button" aria-label={'Remove address at ' + item.address.line1}
              disabled={busy} onClick={() => { setError(''); setRemove(item) }}><Trash2 size={16} /></button>}
          </div>
        </div>
      })}
    </div>
    {edit !== undefined && <AddressEditor saved={edit} onClose={() => setEdit(undefined)}
      onSaved={(id) => { setEdit(undefined); onSelect?.(id); reload() }} />}
    {error && !remove && <p role="alert" className="by-error">{error}</p>}
    {remove && <Dialog title="Remove this address?" onClose={() => { if (!busy) { setError(''); setRemove(null) } }}>
      <div className="by-confirm">
        <Delivery address={remove.address} />
        <p>Previous orders keep their original delivery address.</p>
        {error && <p role="alert" className="by-error">{error}</p>}
        <button className="btn by-danger" disabled={busy} onClick={() => change(remove.id, 'remove')}>
          {busy ? 'Removing…' : 'Remove address'}
        </button>
      </div>
    </Dialog>}
  </>
}

export function Addresses() {
  const { data, error, reload } = useApi<Address[]>(addresses)
  return <div className="by-panel">{error ? <Failure error={error} retry={reload} />
    : !data ? <Skeleton /> : <AddressBook entries={data} reload={reload} />}</div>
}
