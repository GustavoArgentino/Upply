import { useEffect, useState } from 'react'
import { api, ApiError, type User } from './api'
import { fromDto, type Answers } from './lib/profile'
import { resetProgress } from './lib/progress'
import { clearLocalData, setDeletedNotice } from './lib/account'
import { navigate, useRoute } from './lib/router'
import { Shell } from './components/Shell'
import Login from './pages/Login'
import Landing from './pages/Landing'
import Onboarding from './pages/Onboarding'
import Home from './pages/Home'
import Dashboard from './pages/Dashboard'
import Jornada from './pages/Jornada'
import Curriculo from './pages/Curriculo'
import Desenvolvimento from './pages/Desenvolvimento'
import Checklist from './pages/Checklist'
import Glossario from './pages/Glossario'
import NotFound from './pages/NotFound'
import Assistente from './pages/Assistente'
import Entrevistas from './pages/Entrevistas'
import Comunicacao from './pages/Comunicacao'
import Oportunidades from './pages/Oportunidades'
import Privacidade from './pages/Privacidade'

interface Loaded {
  answers: Answers
  step: number
  completed: boolean
}

const msg = (e: unknown) => (e instanceof ApiError ? e.message : 'Ocorreu um erro inesperado.')

interface RouteCtx {
  user: User
  answers: Answers
  busy: boolean
  onRetake: () => void
  onLogout: () => void
  onDeleted: () => void
}

function renderRoute(route: string, c: RouteCtx) {
  const seg = route.split('/').filter(Boolean)
  switch (seg[0]) {
    case undefined:
    case 'entrar': // quem já está logado e abre /entrar vê o início
      return <Dashboard user={c.user} answers={c.answers} />
    case 'jornada':
      return seg.length === 1 ? <Jornada /> : <NotFound />
    case 'curriculo':
      return <Curriculo />
    case 'desenvolvimento':
      return seg.length <= 2 ? <Desenvolvimento moduleId={seg[1]} /> : <NotFound />
    case 'assistente':
      return seg.length === 1 ? <Assistente /> : <NotFound />
    case 'entrevistas':
      return <Entrevistas />
    case 'oportunidades':
      return seg.length === 1 ? <Oportunidades /> : <NotFound />
    case 'comunicacao':
      return seg.length === 1 ? <Comunicacao /> : <NotFound />
    case 'checklist':
      return seg.length === 1 ? <Checklist /> : <NotFound />
    case 'glossario':
      return seg.length === 1 ? <Glossario /> : <NotFound />
    case 'perfil':
      return seg.length === 1 ? (
        <>
          <h1 className="sr-only">Perfil</h1>
          <Home user={c.user} answers={c.answers} busy={c.busy} onRetake={c.onRetake} onLogout={c.onLogout} onDeleted={c.onDeleted} />
        </>
      ) : <NotFound />
    default:
      return <NotFound />
  }
}

export default function App() {
  const route = useRoute()
  const [booting, setBooting] = useState(true)
  const [user, setUser] = useState<User | null>(null)
  const [profile, setProfile] = useState<Loaded | null>(null)
  const [retaking, setRetaking] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api.me().then(setUser).catch(() => setUser(null)).finally(() => setBooting(false))
  }, [])

  const loadProfile = (u: User) => {
    setError(null)
    api
      .getProfile()
      .then((dto) => setProfile({ ...fromDto(dto, u.name), completed: !!dto?.onboardingCompleted }))
      .catch((e) => setError(msg(e)))
  }

  useEffect(() => {
    if (user && !profile) loadProfile(user)
  }, [user]) // eslint-disable-line react-hooks/exhaustive-deps

  // O BFF já apagou tudo e limpou o cookie: limpa o navegador e volta à landing com aviso.
  function accountDeleted() {
    clearLocalData()
    setUser(null)
    setProfile(null)
    setRetaking(false)
    setError(null)
    setDeletedNotice(true)
    navigate('/', { replace: true })
  }

  // O aviso some ao sair da página inicial.
  useEffect(() => {
    if (route !== '/') setDeletedNotice(false)
  }, [route])

  async function logout() {
    setBusy(true)
    setError(null)
    try {
      await api.logout()
      setUser(null)
      setProfile(null)
      setRetaking(false)
      resetProgress()
    } catch (e) {
      setError(msg(e))
    } finally {
      setBusy(false)
    }
  }

  // Página pública: vale logado ou não, e sem esperar o carregamento do perfil.
  if (route === '/privacidade') return <Privacidade />

  if (user && profile && profile.completed && !retaking) {
    return (
      <Shell userName={profile.answers.name.trim() || user.name} busy={busy} onLogout={logout}>
        {error && <p role="alert" className="error">{error}</p>}
        {renderRoute(route, {
          user,
          answers: profile.answers,
          busy,
          onRetake: () => setRetaking(true),
          onLogout: logout,
          onDeleted: accountDeleted,
        })}
      </Shell>
    )
  }

  if (!user && !booting) {
    return route === '/entrar' ? <Login onUser={setUser} /> : <Landing />
  }

  let body
  if (booting) body = <p className="center" role="status">Carregando…</p>
  else if (!user) body = null
  else if (!profile) {
    body = error ? (
      <section className="card">
        <p role="alert" className="error">{error}</p>
        <div className="actions left">
          <button type="button" className="btn" onClick={() => loadProfile(user)}>Tentar novamente</button>
          <button type="button" className="btn secondary" onClick={logout} disabled={busy}>Sair</button>
        </div>
      </section>
    ) : (
      <p className="center" role="status">Carregando seu perfil…</p>
    )
  } else {
    body = (
      <Onboarding
        initial={profile.answers}
        initialStep={retaking && profile.completed ? 0 : profile.step}
        onDone={(answers) => {
          setProfile({ answers, step: 0, completed: true })
          setRetaking(false)
        }}
      />
    )
  }

  return (
    <>
      <header className="header">
        <h1 className="brand">upply</h1>
        <p className="tagline">Seu potencial merece uma oportunidade</p>
      </header>
      <main className="page">{body}</main>
    </>
  )
}
