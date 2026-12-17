import { useId, useState } from 'react'
import { Eye, EyeOff } from 'lucide-react'
import './password-field.css'

type Props = {
  name: 'password' | 'confirmation' | 'currentPassword'
  label: string
  existing?: boolean
  hint?: string | undefined
}

export function PasswordField({ name, label, existing = false, hint }: Props) {
  const [shown, show] = useState(false)
  const id = useId()
  return <div className="login-field">
    <label htmlFor={id}>{label}</label>
    <div className="login-secret">
      <input id={id} name={name} type={shown ? 'text' : 'password'}
        autoComplete={existing ? 'current-password' : 'new-password'}
        minLength={existing ? 1 : 15} maxLength={128} required aria-describedby={hint} />
      <button type="button" aria-label={(shown ? 'Hide ' : 'Show ') + label.toLowerCase()} aria-controls={id}
        onClick={() => show(!shown)}>{shown ? <EyeOff size={19} /> : <Eye size={19} />}</button>
    </div>
  </div>
}
