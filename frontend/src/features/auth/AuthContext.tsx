import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { restore, type Account, type Role } from '../../services/auth'
import { Skeleton } from '../../components/Feedback'

type Auth = {
  user: Account | null
  loading: boolean
  unavailable: boolean
  update: (user: Account | null) => void
}
const AuthContext = createContext<Auth | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Account | null>(null)
  const [loading, setLoading] = useState(true)
  const [unavailable, setUnavailable] = useState(false)
  function update(account: Account | null) {
    setUnavailable(false)
    setUser(account)
  }
  useEffect(() => {
    let active = true
    restore().then(account => { if (active) setUser(account) })
      .catch(() => { if (active) setUnavailable(true) })
      .finally(() => { if (active) setLoading(false) })
    function expire() {
      update(null)
      const next = location.hash.slice(1)
      // A stale cart request may finish while opening a mail link. Never copy a secret to next.
      if (/^(reset|verify|resend|forgot)(\?|$)/.test(next)) return
      location.hash = next.startsWith('expired') ? next : 'expired?next=' + encodeURIComponent(next)
    }
    window.addEventListener('agri:expired', expire)
    return () => {
      active = false
      window.removeEventListener('agri:expired', expire)
    }
  }, [])
  return <AuthContext.Provider value={{ user, loading, unavailable, update }}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const state = useContext(AuthContext)
  if (!state) throw new Error('AuthProvider is missing.')
  return state
}

export function ProtectedRoute({ roles, children, fallback, denied }: {
  roles?: Role[]
  children: (user: Account) => ReactNode
  fallback: ReactNode
  denied: ReactNode
}) {
  const { user, loading } = useAuth()
  if (loading) return <Skeleton count={3} />
  if (!user) return fallback
  if (roles && !roles.includes(user.role)) return denied
  return children(user)
}
