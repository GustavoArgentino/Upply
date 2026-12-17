import { useEffect, useId, useRef, useState } from 'react'
import { ai, aiErrorMessage, type ResumeAnalysis } from '../../lib/ai'
import { AiConsentGate } from '../AiConsent'
import { SpeakButton } from '../interview/SpeakButton'
import { clearTtsCache } from '../../lib/speech'

const MAX_JOB = 4000

const spoken = (a: ResumeAnalysis) =>
  `${a.summary} Pontos fortes. ${a.strengths.join('. ')}. O que melhorar. ${a.improvements.join('. ')}. Sugestões. ${a.suggestions.join('. ')}.`

/** Análise do currículo com IA. Usa o conteúdo atual do editor (não precisa estar salvo) e nunca altera o currículo. */
export function AnalysisPanel({ content }: { content: unknown }) {
  const [open, setOpen] = useState(false)
  const [job, setJob] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [result, setResult] = useState<ResumeAnalysis | null>(null)
  const reqRef = useRef(0)
  const uid = useId()

  useEffect(() => () => { reqRef.current++; clearTtsCache() }, [])

  async function run() {
    const my = ++reqRef.current
    setLoading(true); setError(null)
    try {
      const r = await ai.analyzeResume(content, job.trim() || undefined)
      if (reqRef.current === my) setResult(r)
    } catch (e) {
      if (reqRef.current === my) setError(aiErrorMessage(e))
    } finally {
      if (reqRef.current === my) setLoading(false)
    }
  }

  if (!open) {
    return (
      <div className="ana-bar">
        <button type="button" className="btn secondary" onClick={() => setOpen(true)} aria-expanded="false" aria-controls={`${uid}-ana`}>Analisar com IA</button>
      </div>
    )
  }

  return (
    <section className="card ana" id={`${uid}-ana`} aria-labelledby={`${uid}-h`}>
      <div className="ana-head">
        <h2 id={`${uid}-h`}>Análise do currículo com IA</h2>
        <button type="button" className="btn secondary" onClick={() => setOpen(false)} aria-expanded="true" aria-controls={`${uid}-ana`}>Fechar</button>
      </div>
      <AiConsentGate>
        <p className="hint">Removemos e-mail, telefone e links antes de enviar. A análise usa o que está no editor agora e não muda o seu currículo. São sugestões: ninguém pode garantir uma vaga.</p>
        <label htmlFor={`${uid}-job`}>Descrição da vaga <span className="optional">(opcional)</span></label>
        <textarea id={`${uid}-job`} rows={4} maxLength={MAX_JOB} value={job} onChange={(e) => setJob(e.target.value)} placeholder="Cole aqui o texto da vaga para receber sugestões sob medida." />
        <p className="hint">{job.length}/{MAX_JOB} caracteres</p>
        <button type="button" className="btn" onClick={run} disabled={loading}>{loading ? 'Analisando…' : result ? 'Analisar de novo' : 'Analisar agora'}</button>
        <span className="ana-live" role="status" aria-live="polite">{loading ? 'A IA está lendo seu currículo…' : ''}</span>
        {error && <p className="error" role="alert">{error}</p>}
        {result && (
          <div className="ana-results">
            <div className="card"><h3>Resumo</h3><p>{result.summary}</p></div>
            <div className="card"><h3>Pontos fortes</h3><ul>{result.strengths.map((s, i) => <li key={i}>{s}</li>)}</ul></div>
            <div className="card"><h3>Melhorias</h3><ul>{result.improvements.map((s, i) => <li key={i}>{s}</li>)}</ul></div>
            <div className="card"><h3>Sugestões</h3><ul>{result.suggestions.map((s, i) => <li key={i}>{s}</li>)}</ul></div>
            <SpeakButton key={result.summary.length} text={spoken(result)} label="Ouvir resumo" />
          </div>
        )}
      </AiConsentGate>
    </section>
  )
}
