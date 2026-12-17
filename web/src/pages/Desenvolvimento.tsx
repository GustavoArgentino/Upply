import { IconLearn, TitleIcon } from '../components/art/Icons'
import { Lesson } from '../components/Lesson'
import { Bar, ProgressNotice } from '../components/ProgressBits'
import { getModule, learningModules, moduleCategories } from '../lib/content/modules'
import { useProgress } from '../lib/progress'
import { Link } from '../lib/router'
import NotFound from './NotFound'

export default function Desenvolvimento({ moduleId }: { moduleId?: string }) {
  const p = useProgress()
  if (moduleId) {
    const m = getModule(moduleId)
    return m ? <Lesson module={m} /> : <NotFound />
  }
  const done = learningModules.filter((m) => p.isDone('module', m.id)).length
  return (
    <div className="stack">
      <section className="card">
        <h1 className="greet"><TitleIcon><IconLearn /></TitleIcon>Desenvolvimento</h1>
        <p>Aprender também é se preparar. Aulas curtas com explicações, situações práticas e desafios para o seu dia a dia.</p>
        <ProgressNotice p={p} />
        {!p.loading && (
          <>
            <p role="status"><strong>{done} de {learningModules.length}</strong> aulas concluídas</p>
            <Bar value={done} max={learningModules.length} label="Aulas concluídas" />
          </>
        )}
      </section>
      {moduleCategories.map((cat) => (
        <section key={cat} className="card" aria-labelledby={`cat-${cat}`}>
          <h2 id={`cat-${cat}`}>{cat}</h2>
          <ul className="lesson-list">
            {learningModules.filter((m) => m.category === cat).map((m) => {
              const on = p.isDone('module', m.id)
              return (
                <li key={m.id}>
                  <Link to={`/desenvolvimento/${m.id}`} className="lesson-link">
                    <strong>{m.title}</strong>
                    <span>{m.description}</span>
                    <small>{m.duration} · {on ? 'Concluída' : 'Pendente'}</small>
                  </Link>
                </li>
              )
            })}
          </ul>
        </section>
      ))}
    </div>
  )
}
