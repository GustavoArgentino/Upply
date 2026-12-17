import { type AnchorHTMLAttributes, type MouseEvent, useSyncExternalStore } from 'react'

const EVT = 'upply:navigate'

function subscribe(cb: () => void) {
  window.addEventListener('popstate', cb)
  window.addEventListener(EVT, cb)
  return () => {
    window.removeEventListener('popstate', cb)
    window.removeEventListener(EVT, cb)
  }
}

/** Caminho atual (sem barra final, exceto a raiz). */
export function useRoute(): string {
  const p = useSyncExternalStore(subscribe, () => window.location.pathname)
  return p.length > 1 ? p.replace(/\/+$/, '') : p
}

export function navigate(to: string, opts: { replace?: boolean } = {}) {
  if (to === window.location.pathname + window.location.search) return
  if (opts.replace) window.history.replaceState(null, '', to)
  else window.history.pushState(null, '', to)
  window.dispatchEvent(new Event(EVT))
  window.scrollTo(0, 0)
}

export const isActive = (route: string, to: string, end = false) =>
  to === '/' ? route === '/' : end ? route === to : route === to || route.startsWith(to + '/')

interface LinkProps extends Omit<AnchorHTMLAttributes<HTMLAnchorElement>, 'href'> {
  to: string
  /** Se verdadeiro, só fica ativo na rota exata; senão também em subrotas. */
  end?: boolean
}

export function Link({ to, end, onClick, children, ...rest }: LinkProps) {
  const route = useRoute()
  const active = isActive(route, to, end)
  const handle = (e: MouseEvent<HTMLAnchorElement>) => {
    onClick?.(e)
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || rest.target === '_blank') return
    e.preventDefault()
    navigate(to)
  }
  return (
    <a {...rest} href={to} onClick={handle} aria-current={active ? 'page' : undefined}>
      {children}
    </a>
  )
}
