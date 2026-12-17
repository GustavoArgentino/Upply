import type { CSSProperties } from 'react'
import type { ResumeContent, TemplateId } from '../../lib/resume'

interface Props {
  content: ResumeContent
  template: TemplateId
  accent: string
}

const lin = (v: number) => { const c = v / 255; return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4 }

/** Texto sobre a cor de destaque: escuro (#1F1535) ou branco, o que tiver maior contraste (>= 4,5:1 para qualquer cor). */
export function onAccent(hex: string): string {
  const m = /^#?([0-9a-f]{6})$/i.exec(hex.trim())
  if (!m) return '#FFFFFF'
  const n = parseInt(m[1], 16)
  const L = 0.2126 * lin((n >> 16) & 255) + 0.7152 * lin((n >> 8) & 255) + 0.0722 * lin(n & 255)
  const whiteRatio = 1.05 / (L + 0.05)
  const darkRatio = (L + 0.05) / (0.0108 + 0.05) // luminância relativa de #1F1535 ~ 0,0108
  return whiteRatio >= darkRatio ? '#FFFFFF' : '#1F1535'
}

const period = (a: string, b: string) => [a, b].filter(Boolean).join(' – ')

/** Folha do currículo (A4). Usada na prévia e na impressão. */
export function ResumePreview({ content: c, template, accent }: Props) {
  const p = c.personal
  const contact = [p.city, p.phone, p.email, ...p.links].filter((x) => x.trim())
  const exps = c.experiences.filter((e) => e.role || e.company || e.description)
  const edu = c.education.filter((e) => e.institution || e.course || e.level)
  const langs = c.languages.filter((l) => l.name)
  const courses = c.courses.filter((x) => x.name)
  const skills = c.skills.filter(Boolean)
  const empty = !p.name && !c.summary && !exps.length && !edu.length && !skills.length && !langs.length && !courses.length

  return (
    <div className="rs-sheet-box">
      <article className={`rs-sheet rs-t-${template}`} style={{ '--accent': accent, '--on-accent': onAccent(accent) } as CSSProperties} aria-label="Prévia do currículo">
        <header className="rv-head">
          <h1 className="rv-name">{p.name || 'Seu nome'}</h1>
          {contact.length > 0 && (
            <p className="rv-contact">
              {contact.map((x, i) => <span key={i}>{x}</span>)}
            </p>
          )}
        </header>
        <div className="rv-body">
          {empty && <p className="rv-empty">Comece preenchendo seus dados ao lado. Seu currículo aparece aqui em tempo real.</p>}
          {c.summary.trim() && (
            <section className="rv-sec">
              <h2>Objetivo</h2>
              <p className="rv-text">{c.summary}</p>
            </section>
          )}
          {edu.length > 0 && (
            <section className="rv-sec">
              <h2>Formação</h2>
              {edu.map((e) => (
                <div className="rv-item" key={e.id}>
                  <div className="rv-row">
                    <strong>{[e.course, e.level].filter(Boolean).join(' · ') || e.institution}</strong>
                    <span className="rv-date">{period(e.start, e.end)}</span>
                  </div>
                  {e.institution && (e.course || e.level) && <div className="rv-sub">{e.institution}</div>}
                </div>
              ))}
            </section>
          )}
          {exps.length > 0 && (
            <section className="rv-sec">
              <h2>{c.noExperience ? 'Projetos, voluntariado e vivências' : 'Experiência profissional'}</h2>
              {exps.map((e) => (
                <div className="rv-item" key={e.id}>
                  <div className="rv-row">
                    <strong>{e.role || e.company}</strong>
                    <span className="rv-date">{period(e.start, e.end)}</span>
                  </div>
                  {e.company && e.role && <div className="rv-sub">{e.company}</div>}
                  {e.description.trim() && <p className="rv-text">{e.description}</p>}
                </div>
              ))}
            </section>
          )}
          {skills.length > 0 && (
            <section className="rv-sec">
              <h2>Habilidades</h2>
              <ul className="rv-tags">{skills.map((x, i) => <li key={i}>{x}</li>)}</ul>
            </section>
          )}
          {langs.length > 0 && (
            <section className="rv-sec">
              <h2>Idiomas</h2>
              <ul className="rv-list">{langs.map((l) => <li key={l.id}><strong>{l.name}</strong>{l.level && ` – ${l.level}`}</li>)}</ul>
            </section>
          )}
          {courses.length > 0 && (
            <section className="rv-sec">
              <h2>Cursos e certificados</h2>
              {courses.map((x) => (
                <div className="rv-item" key={x.id}>
                  <div className="rv-row">
                    <strong>{x.name}</strong>
                    <span className="rv-date">{x.year}</span>
                  </div>
                  {(x.institution || x.hours) && <div className="rv-sub">{[x.institution, x.hours && `${x.hours}`].filter(Boolean).join(' · ')}</div>}
                </div>
              ))}
            </section>
          )}
        </div>
      </article>
    </div>
  )
}
