import { OPPORTUNITY_PLATFORMS, SCAM_PRACTICES, SCAM_WARNINGS } from '../../lib/content/scams'

export function ScamTips() {
  return (
    <>
      <section className="card job-scam" aria-labelledby="scam-h">
        <h2 id="scam-h">Como evitar golpes</h2>
        <h3>Sinais de alerta</h3>
        <ul className="job-bullets">{SCAM_WARNINGS.map((t) => <li key={t}>{t}</li>)}</ul>
        <h3>Boas práticas</h3>
        <ul className="job-bullets">{SCAM_PRACTICES.map((t) => <li key={t}>{t}</li>)}</ul>
      </section>
      <section className="card job-scam" aria-labelledby="plat-h">
        <h2 id="plat-h">Outros lugares para procurar</h2>
        <p className="muted">Referências externas, que não são vagas da Upply. Confirme tudo no site oficial de cada organização.</p>
        <ul className="job-plat">
          {OPPORTUNITY_PLATFORMS.map((p) => (
            <li key={p.name}>
              <a href={p.url} target="_blank" rel="noopener noreferrer">{p.name}<span className="sr-only"> (site externo, abre em nova aba)</span></a>
              <span className="hint"> · {p.kind}</span>
              <p>{p.description}</p>
            </li>
          ))}
        </ul>
      </section>
    </>
  )
}
