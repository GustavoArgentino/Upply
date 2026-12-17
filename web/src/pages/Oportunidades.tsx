import { useEffect, useRef, useState, type FormEvent, type KeyboardEvent } from 'react'
import { api, ApiError } from '../api'
import { IconBriefcase, TitleIcon } from '../components/art/Icons'
import { EmptyResumeArt, OfflineArt } from '../components/art/Illustrations'
import { JobCard } from '../components/jobs/JobCard'
import { SavedJobs } from '../components/jobs/SavedJobs'
import { ScamTips } from '../components/jobs/ScamTips'
import {
  jobs, jobsErrorMessage, SAVED_LIMIT_MSG, UNAVAILABLE_MSG,
  type JobModality, type JobResult, type JobType,
} from '../lib/jobs'

const EXAMPLES = ['Jovem aprendiz administrativo', 'Estágio em tecnologia']
const TYPES: [JobType, string][] = [
  ['any', 'Todos'], ['apprenticeship', 'Jovem aprendiz'], ['internship', 'Estágio'],
  ['full_time', 'Tempo integral'], ['part_time', 'Meio período'],
]
const MODALITIES: [JobModality, string][] = [['any', 'Todas'], ['onsite', 'Presencial'], ['hybrid', 'Híbrido'], ['remote', 'Remoto']]

type Tab = 'search' | 'saved'

function suggestion(seeking: string[], interests: string[]): string {
  const s = seeking.find((x) => /aprendiz|estágio/i.test(x))
  const area = interests.find((x) => !/explorando/i.test(x))
  if (s && area) return `${s} em ${area.toLowerCase()}`
  if (s) return s
  return area ?? ''
}

export default function Oportunidades() {
  const [tab, setTab] = useState<Tab>('search')
  const [query, setQuery] = useState('')
  const [location, setLocation] = useState('')
  const [type, setType] = useState<JobType>('any')
  const [modality, setModality] = useState<JobModality>('any')
  const [remaining, setRemaining] = useState<number | null>(null)
  const [results, setResults] = useState<JobResult[]>([])
  const [searched, setSearched] = useState(false)
  const [nextCursor, setNextCursor] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [formError, setFormError] = useState<string | null>(null)
  const [saved, setSaved] = useState<Map<string, string>>(new Map()) // externalId -> id da vaga salva
  const [pending, setPending] = useState<Set<string>>(new Set())
  const [saveError, setSaveError] = useState<string | null>(null)
  const [savedVersion, setSavedVersion] = useState(0)
  const last = useRef<{ q: string; loc: string; t: JobType; m: JobModality } | null>(null)
  const reqId = useRef(0)
  const tabRefs = useRef<Record<Tab, HTMLButtonElement | null>>({ search: null, saved: null })

  useEffect(() => {
    let alive = true
    api.getProfile().then((p) => {
      if (!alive || !p) return
      setQuery((cur) => cur || suggestion(p.seeking ?? [], p.interests ?? []))
    }).catch(() => {})
    jobs.status().then((s) => { if (alive && typeof s?.remaining === 'number') setRemaining(s.remaining) }).catch(() => {})
    jobs.listSaved().then((l) => {
      if (alive) setSaved(new Map(l.map((j) => [j.externalId, j.id])))
    }).catch(() => {})
    return () => { alive = false }
  }, [])

  async function run(cursor: string | null) {
    const params = last.current
    if (!params) return
    const id = ++reqId.current
    setLoading(true)
    setError(null)
    try {
      const r = await jobs.search({
        query: params.q, location: params.loc || 'Brasil', type: params.t, modality: params.m,
        ...(cursor ? { cursor } : {}),
      })
      if (id !== reqId.current) return
      setResults((cur) => {
        if (!cursor) return r.results
        const seen = new Set(cur.map((j) => j.id))
        return [...cur, ...r.results.filter((j) => !seen.has(j.id))]
      })
      setNextCursor(r.nextCursor ?? null)
      setSearched(true)
      jobs.status().then((s) => { if (typeof s?.remaining === 'number') setRemaining(s.remaining) }).catch(() => {})
    } catch (e) {
      if (id !== reqId.current) return
      if (!cursor) { setResults([]); setSearched(false); setNextCursor(null) }
      setError(jobsErrorMessage(e))
    } finally {
      if (id === reqId.current) setLoading(false)
    }
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    const q = query.trim()
    if (q.length < 2) { setFormError('Escreva o cargo ou a área que você procura (pelo menos 2 letras).'); return }
    setFormError(null)
    last.current = { q, loc: location.trim(), t: type, m: modality }
    void run(null)
  }

  async function toggleSave(job: JobResult) {
    setSaveError(null)
    const key = job.id
    const savedId = saved.get(key)
    const prev = new Map(saved)
    setPending((s) => new Set(s).add(key))
    try {
      if (savedId) {
        setSaved((m) => { const n = new Map(m); n.delete(key); return n })
        await jobs.remove(savedId)
      } else {
        setSaved((m) => new Map(m).set(key, 'pending'))
        const r = await jobs.save({
          externalId: job.id, title: job.title, company: job.employer, location: job.location,
          url: job.applyUrl, source: job.source,
        })
        setSaved((m) => new Map(m).set(key, r.id))
      }
      setSavedVersion((v) => v + 1)
    } catch (e) {
      setSaved(prev)
      setSaveError(e instanceof ApiError && e.status === 409 ? SAVED_LIMIT_MSG : jobsErrorMessage(e))
    } finally {
      setPending((s) => { const n = new Set(s); n.delete(key); return n })
    }
  }

  function onRemoved(externalId: string) {
    setSaved((m) => { const n = new Map(m); n.delete(externalId); return n })
  }

  function onTabKey(e: KeyboardEvent) {
    if (e.key !== 'ArrowRight' && e.key !== 'ArrowLeft' && e.key !== 'Home' && e.key !== 'End') return
    e.preventDefault()
    const next: Tab = e.key === 'Home' ? 'search' : e.key === 'End' ? 'saved' : tab === 'search' ? 'saved' : 'search'
    setTab(next)
    tabRefs.current[next]?.focus()
  }

  const unavailable = error === UNAVAILABLE_MSG

  return (
    <section className="opp" aria-labelledby="opp-titulo">
      <h1 id="opp-titulo" className="greet"><TitleIcon><IconBriefcase /></TitleIcon>Oportunidades</h1>
      <p className="muted">Procure vagas de jovem aprendiz, estágio e emprego e salve as que gostar para comparar depois. Não há garantia de contratação: cada empresa faz o próprio processo.</p>
      <p className="opp-warn" role="note">As vagas vêm de uma busca externa. Confirme a empresa e a vaga no site oficial antes de se candidatar.</p>

      <div className="opp-tabs" role="tablist" aria-label="Oportunidades" onKeyDown={onTabKey}>
        {([['search', 'Buscar vagas'], ['saved', 'Vagas salvas']] as const).map(([k, label]) => (
          <button
            key={k} type="button" role="tab" id={`opp-tab-${k}`} aria-selected={tab === k} aria-controls={`opp-panel-${k}`}
            tabIndex={tab === k ? 0 : -1} ref={(el) => { tabRefs.current[k] = el }}
            className={`opp-tab${tab === k ? ' on' : ''}`} onClick={() => setTab(k)}
          >{label}</button>
        ))}
      </div>

      {tab === 'search' ? (
        <div role="tabpanel" id="opp-panel-search" aria-labelledby="opp-tab-search">
          <form className="card opp-form" onSubmit={submit} noValidate>
            <label htmlFor="opp-q">Cargo ou área</label>
            <input id="opp-q" value={query} maxLength={120} onChange={(e) => setQuery(e.target.value)} placeholder="Ex.: auxiliar administrativo" aria-required="true" aria-invalid={!!formError} aria-describedby={formError ? 'opp-qerr' : undefined} />
            {formError && <p id="opp-qerr" className="error" role="alert">{formError}</p>}
            <div className="chip-row opp-chips" role="group" aria-label="Exemplos de busca">
              {EXAMPLES.map((x) => <button key={x} type="button" className="chip" onClick={() => setQuery(x)}>{x}</button>)}
            </div>
            <label htmlFor="opp-loc">Cidade ou estado</label>
            <input id="opp-loc" value={location} maxLength={80} onChange={(e) => setLocation(e.target.value)} placeholder="Brasil" />
            <div className="opp-row">
              <div>
                <label htmlFor="opp-type">Tipo</label>
                <select id="opp-type" value={type} onChange={(e) => setType(e.target.value as JobType)}>
                  {TYPES.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
                </select>
              </div>
              <div>
                <label htmlFor="opp-mod">Modalidade</label>
                <select id="opp-mod" value={modality} onChange={(e) => setModality(e.target.value as JobModality)}>
                  {MODALITIES.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
                </select>
              </div>
            </div>
            <div className="actions left">
              <button type="submit" className="btn" disabled={loading}>{loading && !results.length ? 'Buscando…' : 'Buscar vagas'}</button>
            </div>
            {remaining !== null && <p className="hint">Buscas restantes neste mês: {remaining}</p>}
          </form>

          <div role="status" aria-live="polite" className={loading ? 'opp-loading' : 'sr-only'}>{loading ? 'Buscando vagas…' : ''}</div>
          {saveError && <p role="alert" className="error">{saveError}</p>}

          {error && (
            <div className="card job-state">
              <OfflineArt />
              <p role="alert" className="error">{error}</p>
              {!unavailable && last.current && (
                <button type="button" className="btn secondary" onClick={() => run(results.length ? nextCursor : null)}>Tentar novamente</button>
              )}
            </div>
          )}

          {searched && !error && results.length === 0 && !loading && (
            <div className="card job-state">
              <EmptyResumeArt />
              <p>Nenhuma vaga encontrada. Tente outras palavras ou outra cidade.</p>
            </div>
          )}

          {results.length > 0 && (
            <>
              <p className="muted" aria-live="polite">{results.length} {results.length === 1 ? 'vaga encontrada' : 'vagas encontradas'}</p>
              <ul className="job-list">
                {results.map((j) => (
                  <JobCard key={j.id} job={j} saved={saved.has(j.id)} busy={pending.has(j.id)} onToggleSave={toggleSave} />
                ))}
              </ul>
              {nextCursor && (
                <div className="actions">
                  <button type="button" className="btn secondary" disabled={loading} onClick={() => run(nextCursor)}>
                    {loading ? 'Carregando…' : 'Ver mais resultados'}
                  </button>
                </div>
              )}
            </>
          )}
        </div>
      ) : (
        <div role="tabpanel" id="opp-panel-saved" aria-labelledby="opp-tab-saved">
          <SavedJobs version={savedVersion} onRemoved={onRemoved} />
        </div>
      )}

      <ScamTips />
    </section>
  )
}
