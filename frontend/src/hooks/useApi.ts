import { useCallback, useEffect, useState } from 'react'
import { api } from '../services/api'

export function useApi<T>(path: string | null) {
  const [result, setResult] = useState<{ path: string; data: T | null; error: string } | null>(null)
  const [attempt, setAttempt] = useState(0)
  const reload = useCallback(() => {
    setResult(null)
    setAttempt(a => a + 1)
  }, [])
  useEffect(() => {
    if (path === null) return
    const controller = new AbortController()
    const { signal } = controller
    api<T>(path, 'GET', undefined, signal).then(data => {
      if (!signal.aborted) setResult({ path, data, error: '' })
    }).catch(e => {
      if (!signal.aborted) setResult({ path, data: null, error: e.message })
    })
    return () => controller.abort()
  }, [path, attempt])
  const current = result?.path === path ? result : null
  return { loading: path !== null && !current, data: current?.data ?? null, error: current?.error ?? '', reload }
}
