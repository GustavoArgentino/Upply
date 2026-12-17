import { useState } from 'react'
import { AiConsentGate } from '../components/AiConsent'
import { GlossaryAi, GlossaryAskBox } from '../components/assistant/GlossaryAi'
import { IconGlossary, TitleIcon } from '../components/art/Icons'
import { glossary, normalizeText } from '../lib/content/glossary'

export default function Glossario() {
  const [query, setQuery] = useState('')
  const q = normalizeText(query.trim())
  const found = glossary.filter((e) =>
    normalizeText(`${e.term} ${e.definition} ${e.whereUsed} ${e.example} ${e.related.join(' ')} ${e.note ?? ''}`).includes(q),
  )
  return (
    <div className="stack">
      <section className="card" aria-labelledby="glos-titulo">
        <h1 id="glos-titulo" className="greet"><TitleIcon><IconGlossary /></TitleIcon>Glossário</h1>
        <p>O mercado de trabalho tem palavras que parecem difíceis, mas não precisam ser. Aqui estão os termos em linguagem simples, com exemplos.</p>
        <label htmlFor="glos-busca">Buscar um termo</label>
        <input id="glos-busca" type="search" value={query} maxLength={160} onChange={(e) => setQuery(e.target.value)} placeholder="Ex.: networking, ATS, estágio…" />
        <p className="hint" role="status">
          {q ? (found.length ? `${found.length} ${found.length === 1 ? 'termo encontrado' : 'termos encontrados'}.` : 'Nenhum termo encontrado. Tente outra palavra.') : `${glossary.length} termos no glossário.`}
        </p>
      </section>
      <section className="card" aria-labelledby="glos-ia">
        <h2 id="glos-ia">Não achou o termo?</h2>
        <p>Digite uma palavra que apareceu numa vaga e peça uma explicação simples à IA.</p>
        <AiConsentGate><GlossaryAskBox /></AiConsentGate>
      </section>
      <ul className="glossary-list">
        {found.map((e) => (
          <li key={e.term} className="card">
            <h2>{e.term}</h2>
            <p>{e.definition}</p>
            <p><strong>Onde aparece: </strong>{e.whereUsed}</p>
            <p className="example"><strong>Exemplo: </strong>{e.example}</p>
            {e.note && <p className="muted"><strong>Atenção: </strong>{e.note}</p>}
            <p className="hint">Termos relacionados: {e.related.join(' · ')}</p>
            <GlossaryAi term={e.term} />
          </li>
        ))}
      </ul>
    </div>
  )
}
