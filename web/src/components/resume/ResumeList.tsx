import { useState } from 'react'
import { EmptyResumeArt } from '../art/Illustrations'
import { MAX_RESUMES, TEMPLATES, type ResumeSummary } from '../../lib/resume'

interface Props {
  items: ResumeSummary[]
  busyId: string | number | null
  creating: boolean
  onNew: () => void
  onOpen: (id: string | number) => void
  onDelete: (id: string | number) => void
}

const fmt = (iso: string) => {
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('pt-BR', { day: '2-digit', month: 'short', year: 'numeric' })
}

export function ResumeList({ items, busyId, creating, onNew, onOpen, onDelete }: Props) {
  const [asking, setAsking] = useState<string | number | null>(null)
  const full = items.length >= MAX_RESUMES

  return (
    <section className="card rs-list" aria-labelledby="rs-list-h">
      <div className="rs-list-head">
        <div>
          <h2 id="rs-list-h">Meus currículos</h2>
          <p className="muted">{items.length} de {MAX_RESUMES} currículos. Crie versões diferentes para cada tipo de vaga.</p>
        </div>
        <button type="button" className="btn" onClick={onNew} disabled={full || creating}>{creating ? 'Preparando…' : '+ Novo currículo'}</button>
      </div>
      {full && <p className="hint" role="status">Você atingiu o limite de {MAX_RESUMES} currículos. Exclua um para criar outro.</p>}

      {items.length === 0 ? (
        <div className="rs-empty">
          <EmptyResumeArt />
          <p><strong>Você ainda não tem nenhum currículo.</strong></p>
          <p className="muted">Sem pressa: vamos começar com o que você já nos contou e você completa o resto.</p>
        </div>
      ) : (
        <ul className="rs-cards">
          {items.map((r) => {
            const tpl = TEMPLATES.find((t) => t.id === r.template)?.label ?? r.template
            const confirming = asking === r.id
            return (
              <li key={r.id} className="rs-rcard" style={{ borderTopColor: r.accentColor }}>
                <h3>{r.title}</h3>
                <p className="muted">Modelo {tpl}{fmt(r.updatedAt) && ` · atualizado em ${fmt(r.updatedAt)}`}</p>
                {confirming ? (
                  <div role="alertdialog" aria-label={`Confirmar exclusão de ${r.title}`} className="rs-confirm">
                    <p><strong>Excluir "{r.title}"?</strong> Essa ação não pode ser desfeita.</p>
                    <div className="actions">
                      <button type="button" className="btn secondary" onClick={() => setAsking(null)} autoFocus>Cancelar</button>
                      <button type="button" className="btn danger" disabled={busyId === r.id}
                        onClick={() => { onDelete(r.id); setAsking(null) }}>Sim, excluir</button>
                    </div>
                  </div>
                ) : (
                  <div className="actions">
                    <button type="button" className="btn" onClick={() => onOpen(r.id)} disabled={busyId === r.id}>Editar</button>
                    <button type="button" className="btn secondary" onClick={() => setAsking(r.id)} disabled={busyId === r.id} aria-label={`Excluir ${r.title}`}>Excluir</button>
                  </div>
                )}
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
