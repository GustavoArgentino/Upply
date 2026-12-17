import { useEffect, useState } from 'react'
import { OfflineArt } from './art/Illustrations'
import { api, ApiError, type Health } from '../api'

const SERVICES: { key: keyof Health; label: string }[] = [
  { key: 'bff', label: 'BFF' },
  { key: 'core', label: 'Core' },
  { key: 'ai', label: 'IA' },
  { key: 'opportunities', label: 'Oportunidades' },
]

export function StatusCard() {
  const [health, setHealth] = useState<Health | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

  const load = () => {
    setLoading(true)
    setError(null)
    api
      .health()
      .then(setHealth)
      .catch((e) => {
        setHealth(null)
        setError(e instanceof ApiError ? e.message : 'Ocorreu um erro inesperado.')
      })
      .finally(() => setLoading(false))
  }
  useEffect(load, [])

  return (
    <section className="card" aria-labelledby="status-title">
      <h2 id="status-title">Status dos serviços</h2>
      {error && (
        <div className="art-state">
          <OfflineArt width={96} />
          <p role="alert" className="error">{error}</p>
        </div>
      )}
      <ul className="status-list" aria-busy={loading}>
        {SERVICES.map(({ key, label }) => {
          const up = health?.[key] === 'UP'
          const state = loading ? 'checking' : up ? 'up' : 'down'
          return (
            <li key={key}>
              <span className={`dot ${state}`} aria-hidden="true" />
              <span>{label}</span>
              <strong className={state}>{loading ? 'Verificando…' : up ? 'Online' : 'Offline'}</strong>
            </li>
          )
        })}
      </ul>
      <button type="button" className="btn secondary" onClick={load} disabled={loading}>Atualizar</button>
    </section>
  )
}
