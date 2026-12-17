import { IconRoute, TitleIcon } from '../components/art/Icons'
import { Bar, ProgressNotice } from '../components/ProgressBits'
import { getCheckItem } from '../lib/content/checklist'
import { stages } from '../lib/content/journey'
import { getModule } from '../lib/content/modules'
import { useProgress } from '../lib/progress'
import { Link } from '../lib/router'

export default function Jornada() {
  const p = useProgress()
  return (
    <div className="stack">
      <section className="card">
        <h1 className="greet"><TitleIcon><IconRoute /></TitleIcon>Minha Jornada</h1>
        <p>Cinco etapas para reconhecer seu potencial e se preparar. A ordem é flexível: comece pelo que fizer mais sentido agora.</p>
        <ProgressNotice p={p} />
      </section>
      <ol className="stages">
        {stages.map((s, i) => {
          const tasksDone = s.tasks.filter((t) => p.isDone('checklist', t))
          const modsDone = s.modules.filter((m) => p.isDone('module', m))
          const total = s.tasks.length + s.modules.length
          const done = tasksDone.length + modsDone.length
          return (
            <li key={s.name} className="card stage">
              <h2>Etapa {i + 1} · {s.name}</h2>
              <p><strong>{s.title}</strong></p>
              <p className="muted">{s.description}</p>
              {!p.loading && <><p className="hint">{done} de {total} itens desta etapa</p><Bar value={done} max={total} label={`Progresso da etapa ${s.name}`} /></>}
              <ul className="stage-items">
                {s.modules.map((id) => {
                  const m = getModule(id)
                  return m && <li key={id}><span aria-hidden="true">{p.isDone('module', id) ? '[x]' : '[ ]'}</span> <Link to={`/desenvolvimento/${id}`}>{m.title}</Link><span className="sr-only">{p.isDone('module', id) ? ' (concluída)' : ' (pendente)'}</span></li>
                })}
                {s.tasks.map((id) => {
                  const c = getCheckItem(id)
                  return c && <li key={id}><span aria-hidden="true">{p.isDone('checklist', id) ? '[x]' : '[ ]'}</span> <Link to="/checklist">{c.label}</Link><span className="sr-only">{p.isDone('checklist', id) ? ' (concluído)' : ' (pendente)'}</span></li>
                })}
              </ul>
              <div className="actions left">
                {s.links.map((l) => <Link key={l.to} to={l.to} className="btn secondary linkbtn">{l.label}</Link>)}
              </div>
            </li>
          )
        })}
      </ol>
    </div>
  )
}
