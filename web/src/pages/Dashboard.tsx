import { useMemo } from 'react'
import type { User } from '../api'
import { IconHome, TitleIcon } from '../components/art/Icons'
import { Bar, ProgressNotice } from '../components/ProgressBits'
import { checklistItems } from '../lib/content/checklist'
import { learningModules } from '../lib/content/modules'
import { recommend } from '../lib/content/recommend'
import type { Answers } from '../lib/profile'
import { useProgress } from '../lib/progress'
import { Link } from '../lib/router'

export default function Dashboard({ user, answers }: { user: User; answers: Answers }) {
  const p = useProgress()
  const doneModules = p.doneRefs('module')
  const doneChecks = p.doneRefs('checklist')
  const total = learningModules.length + checklistItems.length
  const done = [...doneModules].filter((id) => learningModules.some((m) => m.id === id)).length +
    [...doneChecks].filter((id) => checklistItems.some((c) => c.id === id)).length
  const recs = useMemo(() => recommend(answers, doneModules), [answers, p.isDone]) // eslint-disable-line react-hooks/exhaustive-deps
  const first = (answers.name.trim() || user.name).split(/\s+/)[0]
  const goal = answers.goal.trim()
  const list = (l: string[]) => l.join(', ')

  return (
    <div className="stack">
      <section className="card" aria-labelledby="inicio-titulo">
        <h1 id="inicio-titulo" className="greet"><TitleIcon><IconHome /></TitleIcon>Olá, {first}</h1>
        <p>Que bom ter você aqui. Vamos dar um passo de cada vez, no seu ritmo.</p>
        {goal && <p className="muted">Seu objetivo: {goal}</p>}
      </section>

      <section className="card" aria-labelledby="prog-titulo">
        <h2 id="prog-titulo">Seu progresso</h2>
        <ProgressNotice p={p} />
        {p.loading ? <p className="muted" role="status">Carregando seu progresso…</p> : (
          <>
            <p><strong>{done} de {total}</strong> itens concluídos ({learningModules.length} aulas e {checklistItems.length} itens de checklist).</p>
            <Bar value={done} max={total} label="Progresso geral" />
          </>
        )}
      </section>

      <section className="card" aria-labelledby="prox-titulo">
        <h2 id="prox-titulo">Próximos passos sugeridos</h2>
        <p className="muted">Sugestões baseadas nas suas respostas do questionário. Elas são apenas pontos de partida.</p>
        <ul className="rec-list">
          {recs.map((r) => (
            <li key={r.key} className="rec">
              <Link to={r.to}><strong>{r.title}</strong></Link>
              <span>{r.description}</span>
              <small className="why">Por que sugerimos: {r.reason}</small>
            </li>
          ))}
        </ul>
      </section>

      <section className="card" aria-labelledby="resumo-titulo">
        <h2 id="resumo-titulo">Resumo do seu perfil</h2>
        <dl className="summary">
          {[
            ['Escolaridade', answers.education],
            ['Curso ou área', answers.course],
            ['Interesses', list([...answers.interests, ...answers.customInterests])],
            ['Buscando', list(answers.seeking)],
            ['Currículo', answers.hasResume],
          ].filter(([, v]) => v).map(([k, v]) => (
            <div className="sum-row" key={k}><dt>{k}</dt><dd>{v}</dd></div>
          ))}
        </dl>
        <p><Link to="/perfil">Ver perfil completo ou refazer o questionário</Link></p>
      </section>
    </div>
  )
}
