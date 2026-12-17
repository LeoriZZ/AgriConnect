import { useEffect, useRef, useState } from 'react'
import { ChevronDown, LayoutDashboard, LogOut, UserRound, LockKeyhole, UserPlus, LogIn } from 'lucide-react'
import { dashboard, logout } from '../../services/auth'
import { toast } from '../../components/Feedback'
import { useAuth } from './AuthContext'

export function AccountMenu({route}: {route:string}) {
  return <Menu key={route} />
}

function Menu() {
  const { user, update, loading } = useAuth()
  const [open, setOpen] = useState(false)
  const button = useRef<HTMLButtonElement>(null)
  const box = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!open) return
    function close(e: Event) {
      if (!box.current?.contains(e.target as Node)) setOpen(false)
    }
    function escape(e: KeyboardEvent) {
      if (e.key === 'Escape') { setOpen(false); button.current?.focus() }
    }
    document.addEventListener('pointerdown', close)
    document.addEventListener('focusin', close)
    document.addEventListener('keydown', escape)
    return () => {
      document.removeEventListener('pointerdown', close)
      document.removeEventListener('focusin', close)
      document.removeEventListener('keydown', escape)
    }
  }, [open])
  const closePanel = () => setOpen(false)
  async function signOut() {
    closePanel()
    try {
      await logout()
      update(null)
      location.hash = 'home'
      toast('Signed out')
    } catch { toast('Unable to sign out. Refresh and try again.', 'error') }
  }
  return <div ref={box} className="identity">
    <button ref={button} className="identity-toggle" disabled={loading} aria-label="Account menu"
      aria-expanded={open} onClick={() => setOpen(!open)}>
      {user ? <span className="identity-avatar">{user.fullName.slice(0,1).toUpperCase()}</span> : <UserRound size={21} />}
      <ChevronDown size={13} />
    </button>
    {open && <div className="identity-panel">
      {user ? <>
        <strong>{user.fullName}</strong>
        <a href={'#' + dashboard(user.role)} onClick={closePanel}><LayoutDashboard />Dashboard</a>
        <a href="#account/profile" onClick={closePanel}><UserRound />My profile</a>
        <a href="#account/security" onClick={closePanel}><LockKeyhole />Security</a>
        <button onClick={signOut}><LogOut />Sign out</button>
      </> : <>
        <a href="#login" onClick={closePanel}><LogIn />Sign in</a>
        <a href="#register" onClick={closePanel}><UserPlus />Create account</a>
      </>}
    </div>}
  </div>
}
