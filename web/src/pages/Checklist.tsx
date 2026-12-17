import { CheckDoneArt } from '../components/art/Illustrations'
import { IconChecklist, TitleIcon } from '../components/art/Icons'
import { Bar, ProgressNotice } from '../components/ProgressBits'
import { checklistItems } from '../lib/content/checklist'
import { useProgress } from '../lib/progress'

export default function Checklist() {
  const p = useProgress()
  const done = checklistItems.filter((c) => p.isDone('checklist', c.id)).length
  return (
    <section className="card" aria-labelledby="check-titulo">
      <h1 id="check-titulo" className="greet"><TitleIcon><IconChecklist /></TitleIcon>Checklist de preparação</h1>
      <p>Pequenos passos contam. Marque o que já está pronto e volte quando quiser atualizar.</p>
      <ProgressNotice p={p} />
      {!p.loading && (
        <>
          <p role="status"><strong>{done} de {checklistItems.length}</strong> itens concluídos</p>
          <Bar value={done} max={checklistItems.length} label="Progresso do checklist" />
          {done === checklistItems.length && (
            <div className="art-state">
              <CheckDoneArt />
              <p><strong>Checklist completo.</strong> Você fez tudo o que estava na lista. Volte quando quiser revisar.</p>
            </div>
          )}
        </>
      )}
      <ul className="check-list">
        {checklistItems.map((c) => {
          const on = p.isDone('checklist', c.id)
          return (
            <li key={c.id}>
              <label className={`check-item${on ? ' on' : ''}`}>
                <input type="checkbox" checked={on} disabled={p.loading} onChange={() => void p.toggle('checklist', c.id)} />
                <span><strong>{c.label}</strong><small>{c.hint}</small></span>
              </label>
            </li>
          )
        })}
      </ul>
    </section>
  )
}
