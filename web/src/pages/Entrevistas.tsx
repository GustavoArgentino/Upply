import { useEffect, useRef, useState } from 'react'
import { ai, aiErrorMessage, type InterviewFeedback } from '../lib/ai'
import { AiConsentGate } from '../components/AiConsent'
import { SpeakButton } from '../components/interview/SpeakButton'
import { CUSTOM_ID, INTERVIEW_TYPES } from '../lib/content/interview'
import { useProgress } from '../lib/progress'
import { clearTtsCache, useDictation } from '../lib/speech'

const MAX_ANSWER = 2000

interface Run {
  id: string
  title: string
  questions: string[]
}

const feedbackText = (f: InterviewFeedback) =>
  `Pontos fortes. ${f.strengths.join('. ')}. Pontos a melhorar. ${f.improvements.join('. ')}. Exemplo de resposta. ${f.exampleAnswer}`

export default function Entrevistas() {
  const progress = useProgress()
  const [run, setRun] = useState<Run | null>(null)
  const [index, setIndex] = useState(0)
  const [finished, setFinished] = useState(false)
  const [answers, setAnswers] = useState<string[]>([])
  const [feedbacks, setFeedbacks] = useState<(InterviewFeedback | null)[]>([])
  const [answer, setAnswer] = useState('')
  const [loading, setLoading] = useState(false)
  const [fbError, setFbError] = useState<string | null>(null)
  const [customName, setCustomName] = useState('')
  const [customQuestion, setCustomQuestion] = useState('')
  const headRef = useRef<HTMLHeadingElement>(null)
  const baseRef = useRef('')
  const reqRef = useRef(0)

  const dict = useDictation((d) => setAnswer(`${baseRef.current}${baseRef.current && d ? ' ' : ''}${d}`.slice(0, MAX_ANSWER)))

  useEffect(() => () => clearTtsCache(), [])
  useEffect(() => { headRef.current?.focus() }, [run, finished, index])

  const done = progress.doneRefs('interview')

  function begin(r: Run) {
    reqRef.current++
    setRun(r); setIndex(0); setFinished(false)
    setAnswers([]); setFeedbacks([]); setAnswer(''); setFbError(null); setLoading(false)
  }

  function leave() {
    dict.stop()
    reqRef.current++
    setRun(null); setFinished(false)
  }

  const feedback = feedbacks[index] ?? null

  async function askFeedback() {
    if (!run) return
    const a = answer.trim()
    if (!a) { setFbError('Escreva ou dite uma resposta antes de pedir feedback.'); return }
    dict.stop()
    const my = ++reqRef.current
    setLoading(true); setFbError(null)
    try {
      const f = await ai.interviewFeedback(run.questions[index], a, run.title)
      if (reqRef.current !== my) return
      setFeedbacks((p) => { const n = [...p]; n[index] = f; return n })
    } catch (e) {
      if (reqRef.current === my) setFbError(aiErrorMessage(e))
    } finally {
      if (reqRef.current === my) setLoading(false)
    }
  }

  function next() {
    if (!run) return
    dict.stop()
    reqRef.current++
    const na = [...answers]; na[index] = answer
    setAnswers(na); setLoading(false); setFbError(null)
    if (index + 1 < run.questions.length) {
      setIndex(index + 1)
      setAnswer(na[index + 1] ?? '')
    } else {
      setFinished(true)
      void progress.set('interview', run.id, true, { answered: na.filter((x) => x.trim()).length, total: run.questions.length })
    }
  }

  function toggleMic() {
    if (dict.listening) { dict.stop(); return }
    baseRef.current = answer.trim()
    dict.start()
  }

  const customReady = customName.trim().length > 0 && customQuestion.trim().length > 0

  // ----- escolha -----
  if (!run) {
    return (
      <section className="itv">
        <h1 tabIndex={-1} ref={headRef}>Simulador de entrevistas</h1>
        <p className="muted">Não existe resposta perfeita. Treinar ajuda você a organizar as ideias e a ficar mais tranquilo(a). Escolha uma simulação para começar.</p>
        <p className="itv-count" role="status">
          {progress.loading ? 'Carregando seu progresso…' : `Simulações concluídas: ${done.size} de ${INTERVIEW_TYPES.length + 1}`}
        </p>
        {progress.loadError && <p className="error" role="alert">{progress.loadError}</p>}
        {progress.saveError && <p className="error" role="alert">{progress.saveError}</p>}

        <div className="itv-grid">
          {INTERVIEW_TYPES.map((t) => (
            <article className="card itv-type" key={t.id}>
              <h2>{t.title}</h2>
              <p>{t.intro}</p>
              <p className="muted">{t.questions.length} perguntas{done.has(t.id) ? ' · concluída' : ''}</p>
              <button type="button" className="btn" onClick={() => begin({ id: t.id, title: t.title, questions: t.questions })}>
                {done.has(t.id) ? 'Fazer de novo' : 'Começar'}<span className="sr-only">: {t.title}</span>
              </button>
            </article>
          ))}
        </div>

        <form className="card itv-custom" onSubmit={(e) => { e.preventDefault(); if (customReady) begin({ id: CUSTOM_ID, title: customName.trim(), questions: [customQuestion.trim()] }) }}>
          <h2>Simulação personalizada</h2>
          <p>Treine a pergunta que mais te preocupa.</p>
          <label htmlFor="itv-cname">Nome da simulação</label>
          <input id="itv-cname" maxLength={80} value={customName} onChange={(e) => setCustomName(e.target.value)} placeholder="Ex.: entrevista para atendente" />
          <label htmlFor="itv-cq">Pergunta que você quer praticar</label>
          <textarea id="itv-cq" rows={3} maxLength={500} value={customQuestion} onChange={(e) => setCustomQuestion(e.target.value)} placeholder="Ex.: Como você lidaria com um cliente irritado?" />
          <button type="submit" className="btn" disabled={!customReady}>Começar simulação</button>
        </form>
      </section>
    )
  }

  // ----- resumo -----
  if (finished) {
    const answered = answers.filter((a) => a.trim()).length
    const withFb = feedbacks.filter(Boolean).length
    return (
      <section className="itv">
        <h1 tabIndex={-1} ref={headRef}>Simulação concluída</h1>
        <div className="card">
          <h2>{run.title}</h2>
          <p>Parabéns por treinar! Você respondeu {answered} de {run.questions.length} pergunta(s) e recebeu feedback em {withFb}. Cada treino deixa você mais seguro(a).</p>
          {progress.saveError && <p className="error" role="alert">{progress.saveError}</p>}
          <p className="muted">Suas respostas ficam só nesta tela e somem ao sair. Se quiser guardar alguma, copie agora.</p>
          <ol className="itv-summary">
            {run.questions.map((q, i) => (
              <li key={i}>
                <strong>{q}</strong>
                <p>{answers[i]?.trim() ? answers[i] : 'Sem resposta.'}</p>
              </li>
            ))}
          </ol>
          <div className="actions">
            <button type="button" className="btn" onClick={() => begin(run)}>Refazer esta simulação</button>
            <button type="button" className="btn secondary" onClick={leave}>Escolher outra simulação</button>
          </div>
        </div>
      </section>
    )
  }

  // ----- pergunta -----
  const q = run.questions[index]
  const last = index + 1 === run.questions.length
  return (
    <section className="itv">
      <p className="itv-meta">{run.title} · pergunta {index + 1} de {run.questions.length}</p>
      <div className="progress" role="progressbar" aria-label="Progresso da simulação" aria-valuemin={0} aria-valuemax={run.questions.length} aria-valuenow={index + 1}>
        <span style={{ width: `${((index + 1) / run.questions.length) * 100}%` }} />
      </div>
      <div className="card">
        <h1 className="itv-q" tabIndex={-1} ref={headRef}>{q}</h1>
        <SpeakButton key={`q-${run.id}-${index}`} text={q} label="Ouvir pergunta" />

        <label htmlFor="itv-answer">Sua resposta</label>
        <textarea
          id="itv-answer" rows={6} maxLength={MAX_ANSWER} value={answer}
          onChange={(e) => setAnswer(e.target.value)}
          placeholder="Escreva como você responderia, com as suas palavras."
        />
        <p className="hint">{answer.length}/{MAX_ANSWER} caracteres</p>

        {dict.supported && (
          <div className="itv-mic">
            <button type="button" className={`btn secondary${dict.listening ? ' itv-rec' : ''}`} onClick={toggleMic} aria-pressed={dict.listening}>
              {dict.listening ? 'Parar de gravar' : 'Gravar resposta por voz'}
            </button>
            <span role="status" aria-live="polite">{dict.listening ? 'Ouvindo… fale com calma.' : ''}</span>
            {dict.error && <p className="error" role="alert">{dict.error}</p>}
            <p className="hint">Ao ditar, o navegador pode enviar seu áudio ao serviço de reconhecimento dele (no Chrome, ao Google). A Upply não salva gravações.</p>
          </div>
        )}

        <AiConsentGate>
          <div className="itv-fb">
            <button type="button" className="btn" onClick={askFeedback} disabled={loading || !answer.trim()}>
              {loading ? 'Analisando…' : feedback ? 'Pedir feedback de novo' : 'Pedir feedback'}
            </button>
            <span role="status" aria-live="polite">{loading ? 'A IA está lendo sua resposta…' : ''}</span>
            {fbError && <p className="error" role="alert">{fbError}</p>}
            {feedback && (
              <div className="itv-fb-cards">
                <div className="card">
                  <h3>Pontos fortes</h3>
                  <ul>{feedback.strengths.map((s, i) => <li key={i}>{s}</li>)}</ul>
                </div>
                <div className="card">
                  <h3>Pontos a melhorar</h3>
                  <ul>{feedback.improvements.map((s, i) => <li key={i}>{s}</li>)}</ul>
                </div>
                <div className="card">
                  <h3>Exemplo de resposta</h3>
                  <blockquote>{feedback.exampleAnswer}</blockquote>
                  <p className="hint">É só uma inspiração. A resposta melhor é a que soa como você e é verdadeira.</p>
                </div>
                <SpeakButton key={`f-${run.id}-${index}-${feedback.exampleAnswer.length}`} text={feedbackText(feedback)} label="Ouvir feedback" />
              </div>
            )}
          </div>
        </AiConsentGate>

        <div className="actions itv-nav">
          <button type="button" className="btn secondary" onClick={leave}>Sair da simulação</button>
          <button type="button" className="btn" onClick={next}>{last ? 'Concluir simulação' : 'Próxima pergunta'}</button>
        </div>
      </div>
    </section>
  )
}
