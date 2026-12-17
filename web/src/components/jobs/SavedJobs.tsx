import { useEffect, useState } from 'react'
import { EmptyResumeArt, OfflineArt } from '../art/Illustrations'
import { isHttps, jobs, jobsErrorMessage, type SavedJob } from '../../lib/jobs'

interface Props {
  /** Chamado quando uma vaga é removida, para sincronizar os botões "Salva" da busca. */
  onRemoved: (externalId: string) => void
  /** Muda quando a lista foi alterada em outra aba da página. */
  version: number
}

export function SavedJobs({ onRemoved, version }: Props) {
  const [items, setItems] = useState<SavedJob[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [confirming, setConfirming] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  function load() {
    setError(null)
    setItems(null)
    jobs.listSaved().then(setItems).catch((e) => setError(jobsErrorMessage(e)))
  }
  useEffect(load, [version])

  async function remove(j: SavedJob) {
    setBusyId(j.id)
    setActionError(null)
    try {
      await jobs.remove(j.id)
      setItems((cur) => (cur ?? []).filter((x) => x.id !== j.id))
      setConfirming(null)
      onRemoved(j.externalId)
    } catch (e) {
      setActionError(jobsErrorMessage(e))
    } finally {
      setBusyId(null)
    }
  }

  if (error) {
    return (
      <div className="card job-state">
        <OfflineArt />
        <p role="alert" className="error">{error}</p>
        <button type="button" className="btn secondary" onClick={load}>Tentar novamente</button>
      </div>
    )
  }
  if (!items) return <p role="status" aria-live="polite" className="center">Carregando suas vagas salvas…</p>
  if (items.length === 0) {
    return (
      <div className="card job-state">
        <EmptyResumeArt />
        <p>Você ainda não salvou nenhuma vaga. Ao buscar, use o botão Salvar para guardar as que quiser comparar depois.</p>
      </div>
    )
  }
  return (
    <>
      {actionError && <p role="alert" className="error">{actionError}</p>}
      <p className="muted" role="status" aria-live="polite">{items.length} {items.length === 1 ? 'vaga salva' : 'vagas salvas'}</p>
      <ul className="job-list">
        {items.map((j) => (
          <li className="card job-card" key={j.id}>
            <h3>{j.title}</h3>
            <p className="job-employer">{[j.company, j.location].filter(Boolean).join(' · ')}</p>
            {j.source && <p className="hint job-source">Fonte: {j.source}</p>}
            <div className="actions left job-actions">
              {isHttps(j.url) && (
                <a className="btn linkbtn" href={j.url} target="_blank" rel="noopener noreferrer">
                  Ver vaga<span className="sr-only"> {j.title} (abre em nova aba)</span>
                </a>
              )}
              {confirming === j.id ? (
                <span className="job-confirm" role="group" aria-label={`Confirmar remoção de ${j.title}`}>
                  <span>Remover esta vaga?</span>
                  <button type="button" className="btn" disabled={busyId === j.id} onClick={() => remove(j)}>Sim, remover</button>
                  <button type="button" className="btn secondary" onClick={() => setConfirming(null)}>Cancelar</button>
                </span>
              ) : (
                <button type="button" className="btn secondary" onClick={() => { setConfirming(j.id); setActionError(null) }}>
                  Remover<span className="sr-only"> vaga {j.title}</span>
                </button>
              )}
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}
