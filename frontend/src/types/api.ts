export type Category = { slug: string; name: string }
export type Health = { status: 'UP' }

export type LoadState<T> =
  | { phase: 'loading' }
  | { phase: 'error' }
  | { phase: 'ready'; data: T }
