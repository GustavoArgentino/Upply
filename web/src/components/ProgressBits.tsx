import { OfflineArt } from './art/Illustrations'
import { useProgress } from '../lib/progress'

/** Barra de progresso acessível (role=progressbar). */
export function Bar({ value, max, label }: { value: number; max: number; label: string }) {
  const pct = max ? Math.round((value / max) * 100) : 0
  return (
    <div className="progress big" role="progressbar" aria-label={label} aria-valuemin={0} aria-valuemax={max} aria-valuenow={value} aria-valuetext={`${pct}%`}>
      <span style={{ width: `${pct}%` }} />
    </div>
  )
}

/** Avisos de falha ao carregar/salvar progresso, sem quebrar a tela. */
export function ProgressNotice({ p }: { p: ReturnType<typeof useProgress> }) {
  return (
    <>
      {p.loadError && (
        <div className="notice" role="alert">
          <OfflineArt width={96} className="art-inline" />
          <p>{p.loadError} Você ainda pode ler todo o conteúdo.</p>
          <button type="button" className="btn secondary" onClick={() => void p.reload()}>Tentar novamente</button>
        </div>
      )}
      {p.saveError && (
        <div className="notice" role="alert">
          <p>{p.saveError}</p>
          <button type="button" className="btn secondary" onClick={p.dismissSaveError}>Entendi</button>
        </div>
      )}
    </>
  )
}
