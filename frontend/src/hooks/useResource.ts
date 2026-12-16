import { useEffect, useState } from 'react'
import type { LoadState } from '../types/api'

export function useResource<T>(load: (signal: AbortSignal) => Promise<T>) {
  const [state, setState] = useState<LoadState<T>>({ phase: 'loading' })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const request = new AbortController()
    load(request.signal).then(data => {
      if (!request.signal.aborted) setState({ phase: 'ready', data })
    }).catch(() => {
      if (!request.signal.aborted) setState({ phase: 'error' })
    })
    return () => request.abort()
  }, [load, attempt])

  function retry() {
    setState({ phase: 'loading' })
    setAttempt(previous => previous + 1)
  }
  return { state, retry }
}
