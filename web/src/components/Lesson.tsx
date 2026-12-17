import { useEffect, useState } from 'react'
import { LESSON_STEPS, type LearningModule } from '../lib/content/modules'
import { useProgress } from '../lib/progress'
import { Link } from '../lib/router'
import { ProgressNotice } from './ProgressBits'

interface LocalState {
  step: number
  draft: string
  checklist: string[]
}
const KEY = 'upply.lesson.v1'
const blank: LocalState = { step: 0, draft: '', checklist: [] }

function readAll(): Record<string, LocalState> {
  try {
    return JSON.parse(localStorage.getItem(KEY) || '{}')
  } catch {
    return {}
  }
}

/** Aula com etapas Aprenda, Veja na prática, Pratique e Conclua. Rascunho e etapa ficam só neste dispositivo. */
export function Lesson({ module: m }: { module: LearningModule }) {
  const p = useProgress()
  const done = p.isDone('module', m.id)
  const [st, setSt] = useState<LocalState>(() => ({ ...blank, ...readAll()[m.id] }))
  useEffect(() => setSt({ ...blank, ...readAll()[m.id] }), [m.id])
  const update = (patch: Partial<LocalState>) =>
    setSt((cur) => {
      const next = { ...cur, ...patch }
      try {
        localStorage.setItem(KEY, JSON.stringify({ ...readAll(), [m.id]: next }))
      } catch { /* armazenamento indisponível */ }
      return next
    })
  const step = Math.min(Math.max(st.step, 0), 3)

  return (
    <article className="card lesson" aria-labelledby="aula-titulo">
      <p className="meta"><span>{m.category}</span><span>{m.duration}</span></p>
      <h1 id="aula-titulo" className="greet">{m.title}</h1>
      <p className="muted"><strong>Objetivo:</strong> {m.objective}</p>
      <ProgressNotice p={p} />

      <div className="lesson-tabs" role="group" aria-label="Etapas da aula">
        {LESSON_STEPS.map((label, i) => (
          <button key={label} type="button" className={`tab${i === step ? ' on' : ''}`} aria-current={i === step ? 'step' : undefined} onClick={() => update({ step: i })}>
            {i + 1}. {label}
          </button>
        ))}
      </div>

      <section className="lesson-stage" aria-live="polite">
        {step === 0 && (
          <>
            <h2>Aprenda</h2>
            {m.learn.map((t, i) => <p key={i}>{t}</p>)}
            <h3>Como colocar em prática</h3>
            <ul>{m.tips.map((t) => <li key={t}>{t}</li>)}</ul>
          </>
        )}
        {step === 1 && (
          <>
            <h2>Veja na prática</h2>
            <h3>{m.exampleTitle}</h3>
            <blockquote>{m.example}</blockquote>
            {m.weeklyPlan && (
              <dl className="summary">
                {m.weeklyPlan.map(([day, act]) => <div className="sum-row" key={day}><dt>{day}</dt><dd>{act}</dd></div>)}
              </dl>
            )}
            {m.checklist && (
              <ul className="check-list">
                {m.checklist.map((item) => {
                  const on = st.checklist.includes(item)
                  return (
                    <li key={item}>
                      <label className={`check-item${on ? ' on' : ''}`}>
                        <input type="checkbox" checked={on} onChange={(e) => update({ checklist: e.target.checked ? [...st.checklist, item] : st.checklist.filter((x) => x !== item) })} />
                        <span>{item}</span>
                      </label>
                    </li>
                  )
                })}
              </ul>
            )}
          </>
        )}
        {step === 2 && (
          <>
            <h2>Pratique</h2>
            <p>{m.practice}</p>
            <label htmlFor="rascunho">Seu rascunho</label>
            <p className="hint">Fica salvo apenas neste dispositivo.</p>
            <textarea id="rascunho" rows={6} value={st.draft} onChange={(e) => update({ draft: e.target.value })} placeholder="Escreva com suas próprias palavras…" />
          </>
        )}
        {step === 3 && (
          <>
            <h2>Conclua</h2>
            <p>{done ? 'Aula concluída. Boa evolução! Você pode voltar e rever quando quiser.' : 'Marque a conclusão quando terminar de explorar e praticar. Você pode voltar a esta aula sempre que quiser.'}</p>
            <button type="button" className={done ? 'btn secondary' : 'btn'} disabled={p.loading} onClick={() => void p.set('module', m.id, !done)} aria-pressed={done}>
              {done ? 'Marcar como pendente' : 'Concluir aula'}
            </button>
          </>
        )}
      </section>

      <div className="actions left">
        {step > 0 && <button type="button" className="btn secondary" onClick={() => update({ step: step - 1 })}>Anterior</button>}
        {step < 3 && <button type="button" className="btn" onClick={() => update({ step: step + 1 })}>Próxima etapa</button>}
        <Link to="/desenvolvimento" className="btn secondary linkbtn">Todas as aulas</Link>
      </div>
    </article>
  )
}
