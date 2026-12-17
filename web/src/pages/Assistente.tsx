import { useEffect, useRef, useState } from 'react'
import { api } from '../api'
import { AiConsentGate } from '../components/AiConsent'
import { AiStatusNotice, useAiStatus } from '../components/assistant/useAiStatus'
import { IconAssistant, TitleIcon } from '../components/art/Icons'
import { ai, aiErrorMessage, type ChatMessage } from '../lib/ai'

const MAX_CHARS = 2000
const MAX_SENT = 20
const SUGGESTIONS = [
  'Como me preparar para o primeiro emprego?',
  'O que escrever no currículo se nunca trabalhei?',
  'Como me apresentar bem em uma entrevista?',
  'Como organizar minha busca por vagas na semana?',
]

/** Resumo curto do perfil, sem nome nem e-mail. */
async function buildProfileSummary(): Promise<string | undefined> {
  try {
    const p = await api.getProfile()
    const parts: string[] = []
    if (p.course) parts.push(`Curso ou área: ${p.course}`)
    if (p.education) parts.push(`Escolaridade: ${p.education}`)
    if (p.interests?.length) parts.push(`Interesses: ${p.interests.slice(0, 8).join(', ')}`)
    if (p.seeking?.length) parts.push(`Busca: ${p.seeking.slice(0, 5).join(', ')}`)
    if (p.goal) parts.push(`Objetivo: ${p.goal}`)
    return parts.length ? parts.join('. ').slice(0, 600) : undefined
  } catch {
    return undefined
  }
}

function Chat() {
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const summary = useRef<Promise<string | undefined> | null>(null)
  const endRef = useRef<HTMLDivElement>(null)
  const inputRef = useRef<HTMLTextAreaElement>(null)

  useEffect(() => { endRef.current?.scrollIntoView({ block: 'nearest' }) }, [messages, busy])

  const send = async (raw: string) => {
    const content = raw.trim()
    if (!content || busy || content.length > MAX_CHARS) return
    const next: ChatMessage[] = [...messages, { role: 'user', content }]
    setMessages(next)
    setText('')
    setError('')
    setBusy(true)
    try {
      summary.current ??= buildProfileSummary()
      const profileSummary = await summary.current
      const { reply } = await ai.chat(next.slice(-MAX_SENT), profileSummary)
      setMessages([...next, { role: 'assistant', content: reply }])
    } catch (e) {
      setError(aiErrorMessage(e))
    } finally {
      setBusy(false)
      inputRef.current?.focus()
    }
  }

  const reset = () => { setMessages([]); setError(''); setText('') }

  return (
    <div className="chat">
      <div className="chat-log" role="log" aria-live="polite" aria-label="Conversa com o assistente" tabIndex={0}>
        {messages.length === 0 && (
          <div className="chat-empty">
            <p>Olá! Posso ajudar com currículo, entrevistas, busca de vagas e organização dos estudos. O que você quer saber?</p>
            <div className="chip-row">
              {SUGGESTIONS.map((s) => (
                <button key={s} type="button" className="chip" disabled={busy} onClick={() => void send(s)}>{s}</button>
              ))}
            </div>
          </div>
        )}
        {messages.map((m, i) => (
          <div key={i} className={`bubble ${m.role === 'user' ? 'me' : 'bot'}`}>
            <span className="bubble-who">{m.role === 'user' ? 'Você' : 'Assistente'}</span>
            <p>{m.content}</p>
          </div>
        ))}
        {busy && <div className="bubble bot typing"><span className="bubble-who">Assistente</span><p>Digitando…</p></div>}
        <div ref={endRef} />
      </div>
      {error && <p className="notice" role="alert">{error}</p>}
      <form className="chat-form" onSubmit={(e) => { e.preventDefault(); void send(text) }}>
        <label htmlFor="chat-input">Sua mensagem</label>
        <textarea
          id="chat-input"
          ref={inputRef}
          rows={3}
          value={text}
          maxLength={MAX_CHARS}
          disabled={busy}
          placeholder="Escreva sua pergunta. Enter envia; Shift+Enter quebra a linha."
          aria-describedby="chat-count chat-warn"
          onChange={(e) => setText(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) { e.preventDefault(); void send(text) }
          }}
        />
        <div className="chat-bar">
          <small id="chat-count">{text.length}/{MAX_CHARS}</small>
          <div className="chat-actions">
            <button type="button" className="btn secondary" onClick={reset} disabled={busy || (messages.length === 0 && !text)}>Nova conversa</button>
            <button type="submit" className="btn" disabled={busy || !text.trim()}>Enviar</button>
          </div>
        </div>
        <p id="chat-warn" className="hint chat-warn">A IA pode errar. Confira as informações importantes.</p>
      </form>
    </div>
  )
}

export default function Assistente() {
  const status = useAiStatus()
  return (
    <div className="stack">
      <section className="card" aria-labelledby="ass-titulo">
        <h1 id="ass-titulo" className="greet"><TitleIcon><IconAssistant /></TitleIcon>Assistente de carreira</h1>
        <p>Tire dúvidas sobre o primeiro emprego, currículo, entrevistas e estudos. O assistente dá sugestões e não promete vaga ou contratação. A conversa fica só nesta página e some ao sair.</p>
      </section>
      <AiConsentGate>
        <section className="card" aria-label="Conversa">
          {status === 'loading' ? <p role="status">Verificando a IA…</p> : status === 'ready' ? <Chat /> : <AiStatusNotice state={status} />}
        </section>
      </AiConsentGate>
    </div>
  )
}
