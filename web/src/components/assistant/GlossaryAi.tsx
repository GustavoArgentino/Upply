import { useState } from 'react'
import { AiConsentGate } from '../AiConsent'
import { ai, aiErrorMessage } from '../../lib/ai'
import { AiStatusNotice, useAiStatus } from './useAiStatus'

interface Explained { explanation: string; example: string }
/** Cache em memória por termo, para não gastar a cota. */
const cache = new Map<string, Explained>()
const keyOf = (t: string) => t.trim().toLocaleLowerCase('pt-BR')

function useExplain() {
  const [data, setData] = useState<Explained | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const run = async (term: string) => {
    const t = term.trim()
    if (!t || busy) return
    const hit = cache.get(keyOf(t))
    if (hit) {
      setData(hit)
      setError('')
      return
    }
    setBusy(true)
    setError('')
    try {
      const r = await ai.glossary(t)
      cache.set(keyOf(t), r)
      setData(r)
    } catch (e) {
      setData(null)
      setError(aiErrorMessage(e))
    } finally {
      setBusy(false)
    }
  }
  return { data, busy, error, run }
}

function Result({ term, data, error }: { term: string; data: Explained | null; error: string }) {
  return (
    <div role="status" aria-live="polite">
      {error && <p className="notice" role="alert">{error}</p>}
      {data && (
        <div className="ai-answer">
          <p><strong>Explicação da IA{term ? ` sobre ${term}` : ''}: </strong>{data.explanation}</p>
          <p className="example"><strong>Exemplo: </strong>{data.example}</p>
          <p className="hint">A IA pode errar. Confira as informações importantes.</p>
        </div>
      )}
    </div>
  )
}

function Inner({ term }: { term: string }) {
  const status = useAiStatus()
  const { data, busy, error, run } = useExplain()
  if (status === 'unconfigured' || status === 'unavailable') return <AiStatusNotice state={status} />
  return (
    <>
      <button type="button" className="btn secondary" disabled={busy || status === 'loading'} onClick={() => void run(term)}>
        {busy ? 'Explicando…' : `Explicar ${term} com IA`}
      </button>
      <Result term={term} data={data} error={error} />
    </>
  )
}

/** Botão "Explicar com IA" de um termo da lista. O aviso de consentimento aparece só depois de clicar. */
export function GlossaryAi({ term }: { term: string }) {
  const [open, setOpen] = useState(false)
  if (!open) {
    return <button type="button" className="btn secondary" onClick={() => setOpen(true)} aria-label={`Explicar ${term} com IA`}>Explicar com IA</button>
  }
  return <div className="ai-box"><AiConsentGate><Inner term={term} /></AiConsentGate></div>
}

/** Campo para pedir a explicação de um termo fora da lista. */
export function GlossaryAskBox() {
  const status = useAiStatus()
  const [term, setTerm] = useState('')
  const [asked, setAsked] = useState('')
  const { data, busy, error, run } = useExplain()
  if (status === 'unconfigured' || status === 'unavailable') return <AiStatusNotice state={status} />
  return (
    <form onSubmit={(e) => { e.preventDefault(); setAsked(term.trim()); void run(term) }}>
      <label htmlFor="glos-ia-termo">Termo para explicar</label>
      <input id="glos-ia-termo" type="text" value={term} maxLength={80} onChange={(e) => setTerm(e.target.value)} placeholder="Ex.: onboarding, PJ, soft skills" />
      <div className="msg-actions">
        <button type="submit" className="btn" disabled={busy || status === 'loading' || !term.trim()}>{busy ? 'Explicando…' : 'Explicar com IA'}</button>
      </div>
      <Result term={asked} data={data} error={error} />
    </form>
  )
}
