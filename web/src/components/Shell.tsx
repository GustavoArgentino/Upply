import { type ReactNode, createContext, useContext, useEffect, useRef, useState } from 'react'
import { Link, useRoute } from '../lib/router'
import { tipKeyFor } from '../lib/content/tips'
import { NAV_ICONS } from './art/Icons'
import { SideTips } from './SideTips'

const FullWidthCtx = createContext<(v: boolean) => void>(() => {})

/** Páginas como o editor de currículo pedem largura total (sem coluna de dicas) enquanto `active`. */
export function useFullWidth(active: boolean) {
  const set = useContext(FullWidthCtx)
  useEffect(() => {
    set(active)
    return () => set(false)
  }, [active, set])
}

export const NAV_ITEMS = [
  { to: '/', label: 'Início' },
  { to: '/jornada', label: 'Minha Jornada' },
  { to: '/curriculo', label: 'Currículo' },
  { to: '/desenvolvimento', label: 'Desenvolvimento' },
  { to: '/entrevistas', label: 'Entrevistas' },
  { to: '/oportunidades', label: 'Oportunidades' },
  { to: '/comunicacao', label: 'Comunicação' },
  { to: '/assistente', label: 'Assistente' },
  { to: '/checklist', label: 'Checklist' },
  { to: '/glossario', label: 'Glossário' },
  { to: '/perfil', label: 'Perfil' },
] as const

function titleFor(route: string) {
  const item = NAV_ITEMS.find((i) => (i.to === '/' ? route === '/' : route === i.to || route.startsWith(i.to + '/')))
  return item?.label ?? 'Página não encontrada'
}

interface Props {
  userName: string
  busy: boolean
  onLogout: () => void
  children: ReactNode
}

/** Casca autenticada: navegação lateral (desktop) / menu recolhível (mobile) e área principal. */
export function Shell({ userName, busy, onLogout, children }: Props) {
  const route = useRoute()
  const [open, setOpen] = useState(false)
  const [full, setFull] = useState(false)
  const tip = tipKeyFor(route)
  const main = useRef<HTMLElement>(null)
  const first = useRef(true)
  const menuBtn = useRef<HTMLButtonElement>(null)
  const nav = useRef<HTMLElement>(null)
  const wasOpen = useRef(false)

  // Gaveta do celular: Esc fecha, rolagem do fundo travada, foco entra no menu e volta ao botão.
  useEffect(() => {
    if (open) {
      wasOpen.current = true
      document.body.style.overflow = 'hidden'
      nav.current?.querySelector<HTMLElement>('a')?.focus()
      const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') setOpen(false) }
      document.addEventListener('keydown', onKey)
      return () => {
        document.removeEventListener('keydown', onKey)
        document.body.style.overflow = ''
      }
    }
    if (wasOpen.current) {
      wasOpen.current = false
      menuBtn.current?.focus()
    }
  }, [open])

  // Ao ampliar a janela para o layout de desktop, a gaveta deixa de existir.
  useEffect(() => {
    const mq = window.matchMedia('(min-width: 880px)')
    const onChange = () => { if (mq.matches) setOpen(false) }
    mq.addEventListener('change', onChange)
    return () => mq.removeEventListener('change', onChange)
  }, [])

  useEffect(() => {
    setOpen(false)
    document.title = `${titleFor(route)} · Upply`
    if (first.current) {
      first.current = false
      return
    }
    // Move o foco para o conteúdo ao trocar de página (leitores de tela e teclado).
    main.current?.focus({ preventScroll: true })
  }, [route])

  return (
    <div className="shell">
      <a className="skip-link" href="#conteudo" onClick={(e) => { e.preventDefault(); main.current?.focus() }}>Ir para o conteúdo</a>
      <header className="shell-top">
        <button
          type="button"
          ref={menuBtn}
          className="menu-btn"
          aria-expanded={open}
          aria-controls="nav-principal"
          aria-label="Abrir menu"
          onClick={() => setOpen(true)}
        >
          <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true" focusable="false">
            <path d="M4 7h16M4 12h16M4 17h16" />
          </svg>
        </button>
        <Link to="/" className="shell-brand" aria-label="Upply, ir para o início">
          <span className="logo-crop"><img src="/upply-logo-tight.png" alt="Upply" width="1313" height="389" /></span>
        </Link>
      </header>
      {open && <div className="nav-backdrop" onClick={() => setOpen(false)} aria-hidden="true" />}
      <nav id="nav-principal" ref={nav} className={`shell-nav${open ? ' open' : ''}`} aria-label="Principal">
        <button type="button" className="nav-close" onClick={() => setOpen(false)} aria-label="Fechar menu">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true" focusable="false">
            <path d="M6 6l12 12M18 6L6 18" />
          </svg>
        </button>
        <ul>
          {NAV_ITEMS.map((i) => {
            const Ico = NAV_ICONS[i.to]
            return (
            <li key={i.to}>
              <Link to={i.to} end={i.to === '/'}>
                <Ico size={20} className="nav-ico" />
                {i.label}
              </Link>
            </li>
            )
          })}
        </ul>
        <div className="nav-foot">
          <p className="nav-user">{userName}</p>
          <button type="button" className="btn secondary nav-logout" onClick={onLogout} disabled={busy}>Sair</button>
        </div>
      </nav>
      <div className="shell-content">
        <div className={`shell-body${full || !tip ? ' single' : ''}${full ? ' full' : ''}`}>
          <main id="conteudo" className="shell-main" tabIndex={-1} ref={main}>
            <FullWidthCtx.Provider value={setFull}>{children}</FullWidthCtx.Provider>
          </main>
          {tip && !full && <SideTips tip={tip} />}
        </div>
      </div>
    </div>
  )
}
