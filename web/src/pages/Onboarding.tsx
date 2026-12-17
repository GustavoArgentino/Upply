import { useRef, useState, useEffect } from 'react'
import { api, ApiError } from '../api'
import { ChoiceGroup } from '../components/Choice'
import { LABELS, OTHER_FIELDS, STEPS, multiOptions, selectOptions, toDto, type Answers } from '../lib/profile'

interface Props {
  initial: Answers
  initialStep: number
  onDone: (a: Answers) => void
}

type Setter = <K extends keyof Answers>(k: K, v: Answers[K]) => void

function InterestPicker({ answers, set }: { answers: Answers; set: Setter }) {
  const [draft, setDraft] = useState('')
  const base = multiOptions.interests
  const options = [...base.slice(0, -1), ...answers.customInterests, base[base.length - 1]]
  const selected = [...answers.interests, ...answers.customInterests]

  function change(next: string[]) {
    set('interests', next.filter((s) => base.includes(s)))
    set('customInterests', next.filter((s) => !base.includes(s)))
  }
  function add() {
    const v = draft.trim().replace(/\s+/g, ' ').slice(0, 80)
    if (!v) return
    const known = base.find((b) => b.toLocaleLowerCase('pt-BR') === v.toLocaleLowerCase('pt-BR')) ?? v
    if (!selected.some((s) => s.toLocaleLowerCase('pt-BR') === known.toLocaleLowerCase('pt-BR')) && selected.length < 30) change([...selected, known])
    setDraft('')
  }
  return (
    <>
      <ChoiceGroup legend={LABELS.interests} options={options} value={selected} onChange={change} multiple />
      <div className="add-row">
        <label htmlFor="custom-interest">Não encontrou sua área? Escreva e adicione</label>
        <div className="row">
          <input
            id="custom-interest" value={draft} maxLength={80} placeholder="Ex.: biotecnologia, moda, música…"
            onChange={(e) => setDraft(e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); add() } }}
          />
          <button type="button" className="btn secondary" disabled={!draft.trim()} onClick={add}>Adicionar</button>
        </div>
      </div>
    </>
  )
}

export default function Onboarding({ initial, initialStep, onDone }: Props) {
  const [a, setA] = useState<Answers>(initial)
  const [step, setStep] = useState(initialStep)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const headingRef = useRef<HTMLHeadingElement>(null)
  const first = useRef(true)

  useEffect(() => {
    if (first.current) { first.current = false; return }
    headingRef.current?.focus()
    window.scrollTo({ top: 0 })
  }, [step])

  const set: Setter = (k, v) => setA((p) => ({ ...p, [k]: v }))
  const current = STEPS[step]
  const last = step === STEPS.length - 1

  async function save(next: number, completed: boolean) {
    setBusy(true)
    setError(null)
    try {
      await api.putProfile(toDto(a, completed, next))
      if (completed) onDone(a)
      else setStep(next)
    } catch (e) {
      setError((e instanceof ApiError ? e.message : 'Ocorreu um erro inesperado.') + ' Suas respostas desta tela continuam aqui; tente novamente.')
    } finally {
      setBusy(false)
    }
  }

  const renderField = (field: string) => {
    const others = OTHER_FIELDS.filter((o) => o.question === field)
    return (
      <div className="survey-field" key={field}>
        {field === 'interests' ? (
          <InterestPicker answers={a} set={set} />
        ) : field === 'course' ? (
          <>
            <label htmlFor="course">{LABELS.course}</label>
            <input id="course" value={a.course} maxLength={300} onChange={(e) => set('course', e.target.value)} placeholder="Ex.: enfermagem, música, ciência de dados…" />
            <p className="hint">Não precisa escolher de uma lista: escreva o curso ou a área que combina com você.</p>
          </>
        ) : field === 'goal' ? (
          <>
            <label htmlFor="goal">{LABELS.goal}</label>
            <textarea id="goal" rows={3} maxLength={300} value={a.goal} onChange={(e) => set('goal', e.target.value)} placeholder="Pode ser uma área, uma experiência ou algo que queira aprender…" />
          </>
        ) : selectOptions[field] ? (
          <ChoiceGroup legend={LABELS[field]} options={selectOptions[field]} value={a[field as keyof Answers] as string} onChange={(v) => set(field as keyof Answers, v as never)} />
        ) : (
          <ChoiceGroup legend={LABELS[field]} options={multiOptions[field]} value={a[field as keyof Answers] as string[]} onChange={(v) => set(field as keyof Answers, v as never)} multiple />
        )}
        {others.map((o) => (
          <div className="other" key={o.key}>
            <label htmlFor={`o-${o.key}`}>{o.label} <span className="optional">(opcional)</span></label>
            <textarea id={`o-${o.key}`} rows={o.rows} maxLength={400} value={a[o.key]} placeholder={o.placeholder} onChange={(e) => set(o.key, e.target.value)} />
          </div>
        ))}
      </div>
    )
  }

  return (
    <section className="card onboarding" aria-labelledby="ob-title">
      <div className="meta">
        <span>Seu perfil profissional</span>
        <span>Etapa {step + 1} de {STEPS.length}</span>
      </div>
      <div className="progress" role="progressbar" aria-label="Progresso do questionário" aria-valuemin={1} aria-valuemax={STEPS.length} aria-valuenow={step + 1} aria-valuetext={`Etapa ${step + 1} de ${STEPS.length}`}>
        <span style={{ width: `${((step + 1) / STEPS.length) * 100}%` }} />
      </div>
      <h2 id="ob-title" ref={headingRef} tabIndex={-1}>{current.title}</h2>
      <p className="muted">{current.subtitle}</p>

      <form onSubmit={(e) => { e.preventDefault(); void save(last ? step : step + 1, last) }}>
        {step === 0 && (
          <div className="survey-field">
            <label htmlFor="pref-name">Como podemos chamar você? <span className="optional">(opcional)</span></label>
            <input id="pref-name" value={a.name} maxLength={100} autoComplete="given-name" onChange={(e) => set('name', e.target.value)} placeholder="Seu nome ou apelido" />
          </div>
        )}
        {current.fields.map(renderField)}
        {error && <p role="alert" className="error">{error}</p>}
        <div className="footer">
          <p className="muted">{last ? 'Suas respostas ajudam a personalizar sua jornada.' : 'Salvamos seu progresso a cada etapa. Você pode voltar depois.'}</p>
          <div className="actions">
            {step > 0 && (
              <button type="button" className="btn secondary" disabled={busy} onClick={() => setStep(step - 1)}>Voltar</button>
            )}
            <button type="submit" className="btn" disabled={busy}>
              {busy ? 'Salvando…' : last ? 'Concluir' : 'Continuar'}
            </button>
          </div>
        </div>
      </form>
    </section>
  )
}
