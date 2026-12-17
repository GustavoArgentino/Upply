import { useId, useState, type ReactNode } from 'react'

interface FieldProps {
  label: string
  value: string
  onChange: (v: string) => void
  type?: string
  maxLength?: number
  placeholder?: string
  hint?: string
  autoComplete?: string
  inputMode?: 'text' | 'email' | 'tel' | 'url'
}

export function TextField({ label, value, onChange, type = 'text', maxLength = 150, placeholder, hint, autoComplete, inputMode }: FieldProps) {
  const id = useId()
  return (
    <div className="rs-field">
      <label htmlFor={id}>{label}</label>
      <input id={id} type={type} value={value} maxLength={maxLength} placeholder={placeholder} autoComplete={autoComplete}
        inputMode={inputMode} aria-describedby={hint ? `${id}-h` : undefined} onChange={(e) => onChange(e.target.value)} />
      {hint && <p className="hint" id={`${id}-h`}>{hint}</p>}
    </div>
  )
}

export function TextArea({ label, value, onChange, maxLength = 1200, placeholder, hint, rows = 4 }: FieldProps & { rows?: number }) {
  const id = useId()
  return (
    <div className="rs-field">
      <label htmlFor={id}>{label}</label>
      <textarea id={id} value={value} rows={rows} maxLength={maxLength} placeholder={placeholder}
        aria-describedby={hint ? `${id}-h` : undefined} onChange={(e) => onChange(e.target.value)} />
      {hint && <p className="hint" id={`${id}-h`}>{hint}</p>}
    </div>
  )
}

/** Seção do editor (fieldset + legenda). */
export function Section({ title, intro, children }: { title: string; intro?: string; children: ReactNode }) {
  return (
    <fieldset className="rs-section">
      <legend>{title}</legend>
      {intro && <p className="hint">{intro}</p>}
      {children}
    </fieldset>
  )
}

/** Cartão de um item repetível, com botão de remover. */
export function ItemCard({ title, onRemove, children }: { title: string; onRemove: () => void; children: ReactNode }) {
  return (
    <div className="rs-item" role="group" aria-label={title}>
      <div className="rs-item-head">
        <strong>{title}</strong>
        <button type="button" className="rs-link danger" onClick={onRemove} aria-label={`Remover ${title}`}>Remover</button>
      </div>
      {children}
    </div>
  )
}

/** Lista de textos curtos (habilidades, links) com chips. */
export function TagInput({ label, items, onChange, max, maxLength = 60, placeholder, suggestions = [], hint }: {
  label: string; items: string[]; onChange: (v: string[]) => void; max: number; maxLength?: number
  placeholder?: string; suggestions?: string[]; hint?: string
}) {
  const id = useId()
  const [draft, setDraft] = useState('')
  const has = (v: string) => items.some((x) => x.toLocaleLowerCase('pt-BR') === v.toLocaleLowerCase('pt-BR'))
  function add(raw: string) {
    const v = raw.trim().replace(/\s+/g, ' ').slice(0, maxLength)
    if (!v || has(v) || items.length >= max) return
    onChange([...items, v])
    setDraft('')
  }
  const sugg = suggestions.filter((s) => !has(s)).slice(0, 8)
  return (
    <div className="rs-field">
      <label htmlFor={id}>{label}</label>
      {hint && <p className="hint">{hint}</p>}
      {items.length > 0 && (
        <ul className="rs-chips" aria-label={label}>
          {items.map((x, i) => (
            <li key={`${x}-${i}`}>
              <span>{x}</span>
              <button type="button" aria-label={`Remover ${x}`} onClick={() => onChange(items.filter((_, j) => j !== i))}>×</button>
            </li>
          ))}
        </ul>
      )}
      <div className="row">
        <input id={id} value={draft} maxLength={maxLength} placeholder={placeholder} disabled={items.length >= max}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); add(draft) } }} />
        <button type="button" className="btn secondary" onClick={() => add(draft)} disabled={!draft.trim() || items.length >= max}>Adicionar</button>
      </div>
      {items.length >= max && <p className="hint">Limite de {max} itens atingido.</p>}
      {sugg.length > 0 && items.length < max && (
        <div className="rs-sugg">
          <span className="hint">Sugestões:</span>
          {sugg.map((s) => <button type="button" key={s} className="rs-pill" onClick={() => add(s)}>+ {s}</button>)}
        </div>
      )}
    </div>
  )
}
