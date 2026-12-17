export function parseRoute(hash: string) {
  const [path, query] = hash.replace(/^#/, '').split('?')
  const route = path || 'home'
  const params = new URLSearchParams(query)
  return {route, params, root: route.split('/')[0]!}
}

export function protectedRoles(route: string) {
  if (/^account\/(profile|security)$/.test(route)) return ['FARMER', 'CUSTOMER', 'ADMIN'] as const
  if (/^admin(\/|$)/.test(route)) return ['ADMIN'] as const
  if (/^farmer(\/|$)/.test(route)) return ['FARMER'] as const
  if (/^(account|cart|checkout|confirmation)(\/|$)/.test(route)) return ['CUSTOMER'] as const
  return null
}
