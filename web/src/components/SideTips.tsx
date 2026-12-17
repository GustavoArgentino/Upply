import { useSyncExternalStore } from 'react'
import { TIPS, type TipKey } from '../lib/content/tips'

export const WIDE_QUERY = '(min-width: 1200px)'

/** Verdadeiro quando a mídia combina. Usado para só baixar a imagem quando a coluna lateral aparece. */
export function useMediaQuery(query: string): boolean {
  return useSyncExternalStore(
    (cb) => {
      const m = window.matchMedia(query)
      m.addEventListener('change', cb)
      return () => m.removeEventListener('change', cb)
    },
    () => window.matchMedia(query).matches,
    () => false,
  )
}

function BulbIcon() {
  return (
    <svg className="tips-icon" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
      <path d="M9 18h6M10 21h4" />
      <path d="M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0 0 12 3z" />
    </svg>
  )
}

/** Coluna lateral "Dicas": cartão de dicas (sempre) e imagem (só em telas largas). */
export function SideTips({ tip }: { tip: TipKey }) {
  const wide = useMediaQuery(WIDE_QUERY)
  const set = TIPS[tip]
  return (
    <aside className="side-tips" aria-label="Dicas">
      <div className="card tips-card">
        <h2 className="tips-title"><BulbIcon /> {set.title}</h2>
        <ul className="tips-list">
          {set.tips.map((t) => <li key={t}>{t}</li>)}
        </ul>
      </div>
      {wide && (
        <img className="tips-img" src={set.image.src} alt={set.image.alt} width="300" height="225" style={{ objectPosition: set.image.position }} loading="lazy" decoding="async" />
      )}
    </aside>
  )
}
