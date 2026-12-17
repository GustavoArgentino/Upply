import { useState } from 'react'
import { AiConsentGate } from '../components/AiConsent'
import { useCopy } from '../components/assistant/useCopy'
import { AiStatusNotice, useAiStatus } from '../components/assistant/useAiStatus'
import { IconMail, TitleIcon } from '../components/art/Icons'
import { ai, aiErrorMessage, type MessageKind } from '../lib/ai'
import { messageTemplates } from '../lib/content/messages'

function AiPersonalize({ kind, draft, onResult }: { kind: MessageKind; draft: string; onResult: (t: string) => void }) {
  const status = useAiStatus()
  const [context, setContext] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [done, setDone] = useState(false)

  if (status === 'unconfigured' || status === 'unavailable') return <AiStatusNotice state={status} />

  const run = async () => {
    setBusy(true)
    setError('')
    setDone(false)
    try {
      const { text } = await ai.message(kind, context.trim(), draft)
      onResult(text)
      setDone(true)
    } catch (e) {
      setError(aiErrorMessage(e))
    } finally {
      setBusy(false)
    }
  }
  return (
    <div className="ai-box">
      <label htmlFor="msg-ctx">Contexto para a IA (vaga, empresa, o que quer destacar)</label>
      <textarea id="msg-ctx" rows={3} maxLength={1000} value={context} onChange={(e) => setContext(e.target.value)} placeholder="Ex.: vaga de auxiliar administrativo na empresa X; quero destacar que organizo bem meu tempo." />
      <small>{context.length}/1000. Não inclua dados sensíveis.</small>
      <div className="msg-actions">
        <button type="button" className="btn" onClick={() => void run()} disabled={busy || status === 'loading' || !context.trim()}>{busy ? 'Personalizando…' : 'Personalizar com IA'}</button>
      </div>
      {error && <p className="notice" role="alert">{error}</p>}
      {done && <p className="hint" role="status">Texto atualizado acima. Revise e ajuste antes de enviar.</p>}
      <p className="hint">A IA pode errar. Confira as informações importantes.</p>
    </div>
  )
}

export default function Comunicacao() {
  const [selected, setSelected] = useState(messageTemplates[0].id)
  const [text, setText] = useState(messageTemplates[0].text)
  const { status, copy } = useCopy()
  const chosen = messageTemplates.find((t) => t.id === selected) ?? messageTemplates[0]

  const choose = (id: string) => {
    setSelected(id)
    setText(messageTemplates.find((t) => t.id === id)?.text ?? '')
  }

  return (
    <div className="stack">
      <section className="card" aria-labelledby="com-titulo">
        <h1 id="com-titulo" className="greet"><TitleIcon><IconMail /></TitleIcon>Comunicação profissional</h1>
        <p>Use os modelos como ponto de partida e personalize com informações verdadeiras. Trocar os trechos entre colchetes deixa a mensagem com a sua voz.</p>
        <fieldset className="msg-pick">
          <legend>Escolha um modelo</legend>
          <div className="chip-row">
            {messageTemplates.map((t) => (
              <button key={t.id} type="button" className={`chip${t.id === selected ? ' on' : ''}`} aria-pressed={t.id === selected} onClick={() => choose(t.id)}>{t.title}</button>
            ))}
          </div>
        </fieldset>
      </section>
      <section className="card" aria-labelledby="com-edit">
        <h2 id="com-edit">{chosen.title}</h2>
        <label htmlFor="msg-text">Texto da mensagem (editável)</label>
        <textarea id="msg-text" rows={10} value={text} maxLength={4000} onChange={(e) => setText(e.target.value)} />
        <div className="msg-actions">
          <button type="button" className="btn" onClick={() => void copy(text)}>Copiar mensagem</button>
          <button type="button" className="btn secondary" onClick={() => setText(chosen.text)}>Restaurar modelo</button>
          <span role="status" className="copy-status">
            {status === 'ok' && 'Mensagem copiada.'}
            {status === 'fail' && 'Não foi possível copiar. Selecione o texto e copie manualmente.'}
          </span>
        </div>
        <p className="hint">Revise antes de enviar. Uma mensagem educada e verdadeira ajuda você a se apresentar bem, mas não garante resposta ou contratação.</p>
      </section>
      <section className="card" aria-labelledby="com-ai">
        <h2 id="com-ai">Personalizar com IA</h2>
        <p>Opcional. A IA reescreve o texto acima com base no contexto que você informar.</p>
        <AiConsentGate>
          <AiPersonalize kind={chosen.kind} draft={text} onResult={setText} />
        </AiConsentGate>
      </section>
    </div>
  )
}
