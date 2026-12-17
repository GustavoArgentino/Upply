import { useState, type FormEvent } from 'react'
import { api, ApiError, type User } from '../api'
import { Link } from '../lib/router'
import { Logo } from './Landing'
import '../landing.css'

const ERRORS: Record<string, string> = {
  login_cancelado: 'O login foi cancelado. Se quiser, tente novamente.',
  login_falhou: 'Não foi possível entrar agora. Tente novamente em instantes.',
  email_nao_verificado: 'Seu e-mail do Google ainda não foi verificado. Verifique-o e tente de novo.',
  login_indisponivel: 'O login está indisponível no momento. Tente novamente mais tarde.',
}

function GoogleLogo() {
  return (
    <svg width="20" height="20" viewBox="0 0 48 48" aria-hidden="true" focusable="false">
      <path fill="#EA4335" d="M24 9.5c3.5 0 6.6 1.2 9.1 3.6l6.8-6.8C35.8 2.4 30.3 0 24 0 14.6 0 6.5 5.4 2.6 13.2l7.9 6.1C12.4 13.6 17.7 9.5 24 9.5z" />
      <path fill="#4285F4" d="M46.5 24.5c0-1.6-.1-3.1-.4-4.5H24v9h12.7c-.6 3-2.3 5.5-4.8 7.2l7.6 5.9c4.4-4.1 7-10.1 7-17.6z" />
      <path fill="#FBBC05" d="M10.5 28.7a14.5 14.5 0 0 1 0-9.4l-7.9-6.1a24 24 0 0 0 0 21.6l7.9-6.1z" />
      <path fill="#34A853" d="M24 48c6.5 0 11.9-2.1 15.9-5.8l-7.6-5.9c-2.1 1.4-4.9 2.3-8.3 2.3-6.3 0-11.6-4.1-13.5-9.8l-7.9 6.1C6.5 42.6 14.6 48 24 48z" />
    </svg>
  )
}

function DevLogin({ onUser }: { onUser: (u: User) => void }) {
  const [email, setEmail] = useState('')
  const [name, setName] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      onUser(await api.devLogin(email.trim(), name.trim()))
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Ocorreu um erro inesperado.')
      setBusy(false)
    }
  }

  return (
    <form className="lp-dev" onSubmit={submit}>
      <label htmlFor="dev-email">E-mail</label>
      <input id="dev-email" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
      <label htmlFor="dev-name">Nome</label>
      <input id="dev-name" type="text" autoComplete="name" required value={name} onChange={(e) => setName(e.target.value)} />
      <button type="submit" className="lp-btn primary" disabled={busy}>{busy ? 'Entrando…' : 'Entrar'}</button>
      {error && <p role="alert" className="lp-err">{error}</p>}
    </form>
  )
}

export default function Login({ onUser }: { onUser: (u: User) => void }) {
  const params = new URLSearchParams(window.location.search)
  const code = params.get('erro')
  const errorText = code ? ERRORS[code] ?? 'Não foi possível entrar. Tente novamente.' : null
  const showDev = import.meta.env.DEV && params.get('dev') === '1'

  return (
    <div className="lp">
      <a className="lp-skip" href="#conteudo">Ir para o conteúdo</a>
      <header className="lp-top">
        <div className="lp-wrap"><Logo /></div>
      </header>
      <main id="conteudo" className="lp-login" tabIndex={-1}>
        <section className="lp-card" aria-labelledby="login-title">
          <h1 id="login-title">Entrar na Upply</h1>
          <p>Se for sua primeira vez, sua conta é criada automaticamente.</p>
          {errorText && <p role="alert" className="lp-err">{errorText}</p>}
          <button type="button" className="lp-google" onClick={() => window.location.assign('/api/auth/google/login')}>
            <GoogleLogo />
            <span>Entrar com Google</span>
          </button>
          <p className="lp-fine">
            Sua privacidade importa: guardamos só o necessário (e-mail e nome da conta Google, respostas, currículos, vagas salvas e progresso). Não guardamos senha, gravações de voz nem data de nascimento. Os recursos de IA, opcionais, enviam o texto escrito ao Google Gemini, e você vê um aviso antes.
          </p>
          <p className="lp-fine">Leia a nossa <Link to="/privacidade">política de privacidade</Link>.</p>
          {showDev && <DevLogin onUser={onUser} />}
          <Link to="/" className="lp-back">Voltar para o início</Link>
        </section>
      </main>
    </div>
  )
}
