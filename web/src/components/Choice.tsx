import { useId } from 'react'

interface Props {
  legend: string
  options: string[]
  value: string | string[]
  onChange: (v: any) => void
  multiple?: boolean
}

/** Grupo de opções acessível: radios (única) ou checkboxes (múltipla) dentro de fieldset. */
export function ChoiceGroup({ legend, options, value, onChange, multiple = false }: Props) {
  const name = useId()
  const selected = Array.isArray(value) ? value : value ? [value] : []
  return (
    <fieldset className="field">
      <legend>{legend}</legend>
      {multiple && <p className="hint">Pode marcar mais de uma opção.</p>}
      <div className="choices">
        {options.map((opt) => {
          const on = selected.includes(opt)
          return (
            <label key={opt} className={`choice${on ? ' on' : ''}`}>
              <input
                type={multiple ? 'checkbox' : 'radio'}
                name={name}
                checked={on}
                onChange={() => onChange(multiple ? (on ? selected.filter((s) => s !== opt) : [...selected, opt]) : opt)}
              />
              <span>{opt}</span>
            </label>
          )
        })}
      </div>
    </fieldset>
  )
}
