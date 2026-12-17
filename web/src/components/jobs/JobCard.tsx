import { useState } from 'react'
import { isHttps, modalityLabel, relativeDate, typeLabel, type JobResult } from '../../lib/jobs'

interface Props {
  job: JobResult
  saved: boolean
  busy: boolean
  onToggleSave: (job: JobResult) => void
}

export function JobCard({ job, saved, busy, onToggleSave }: Props) {
  const [logoOk, setLogoOk] = useState(true)
  const when = relativeDate(job.postedAt) ?? (job.postedText?.trim() || null)
  const meta = [job.location, typeLabel(job.type), modalityLabel(job.modality), when].filter(Boolean)
  return (
    <li className="card job-card">
      <div className="job-head">
        {isHttps(job.logo) && logoOk ? (
          <img className="job-logo" src={job.logo} alt="" width="44" height="44" loading="lazy" referrerPolicy="no-referrer" onError={() => setLogoOk(false)} />
        ) : (
          <span className="job-logo job-logo-fb" aria-hidden="true">{(job.employer || '?').trim().charAt(0).toUpperCase()}</span>
        )}
        <div className="job-titles">
          <h3>{job.title}</h3>
          <p className="job-employer">{job.employer}</p>
        </div>
      </div>
      <ul className="job-meta" aria-label="Detalhes da vaga">
        {meta.map((m, i) => <li key={i}>{m}</li>)}
        {job.salary && <li>Salário: {job.salary}</li>}
      </ul>
      {job.snippet && <p className="job-snippet">{job.snippet}</p>}
      <p className="hint job-source">Fonte: {job.source}</p>
      <div className="actions left job-actions">
        {isHttps(job.applyUrl) && (
          <a className="btn linkbtn" href={job.applyUrl} target="_blank" rel="noopener noreferrer">
            Ver vaga<span className="sr-only"> {job.title} (abre em nova aba)</span>
          </a>
        )}
        <button type="button" className="btn secondary" aria-pressed={saved} disabled={busy} onClick={() => onToggleSave(job)}>
          {saved ? 'Salva' : 'Salvar'}<span className="sr-only"> vaga {job.title}</span>
        </button>
      </div>
    </li>
  )
}
