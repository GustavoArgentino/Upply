import { useSpeaker } from '../../lib/speech'

/** Botão "Ouvir ..." / "Parar". O áudio só é gerado quando a pessoa clica. */
export function SpeakButton({ text, label }: { text: string; label: string }) {
  const { state, fallback, error, speak, stop } = useSpeaker()
  const busy = state === 'loading' || state === 'playing'
  return (
    <div className="speak">
      <button type="button" className="btn secondary" onClick={() => (busy ? stop() : void speak(text))} disabled={!text.trim()}>
        {busy ? 'Parar' : label}
      </button>
      <span className="speak-note" role="status" aria-live="polite">
        {state === 'loading' ? 'Preparando o áudio…' : state === 'playing' ? (fallback ? 'Tocando. Usando a voz do navegador.' : 'Tocando o áudio.') : ''}
      </span>
      {state === 'error' && <span className="error" role="alert">{error}</span>}
    </div>
  )
}
