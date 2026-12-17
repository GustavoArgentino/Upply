import { hasAiConsent } from '../components/AiConsent'
import { useCallback, useEffect, useRef, useState } from 'react'
import { ai } from './ai'
import { ApiError } from '../api'

/* ---------- Ditado (SpeechRecognition do navegador) ---------- */

interface RecEvent { results: ArrayLike<ArrayLike<{ transcript: string }>> }
interface Rec {
  lang: string; interimResults: boolean; continuous: boolean
  onresult: ((e: RecEvent) => void) | null
  onerror: ((e: { error: string }) => void) | null
  onend: (() => void) | null
  start(): void; stop(): void; abort(): void
}
type RecCtor = new () => Rec

function recCtor(): RecCtor | null {
  if (typeof window === 'undefined') return null
  const w = window as unknown as { SpeechRecognition?: RecCtor; webkitSpeechRecognition?: RecCtor }
  return w.SpeechRecognition ?? w.webkitSpeechRecognition ?? null
}

export const dictationSupported = () => recCtor() !== null

/**
 * Ditado por voz. `onText(texto)` recebe o texto completo ditado nesta gravação (final + parcial);
 * quem chama junta com o que já estava escrito. Nada é guardado fora do estado da página.
 */
export function useDictation(onText: (dictated: string) => void) {
  const supported = dictationSupported()
  const [listening, setListening] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const recRef = useRef<Rec | null>(null)
  const cb = useRef(onText)
  cb.current = onText

  const stop = useCallback(() => { recRef.current?.stop() }, [])

  const start = useCallback(() => {
    const C = recCtor()
    if (!C || recRef.current) return
    setError(null)
    const r = new C()
    r.lang = 'pt-BR'
    r.interimResults = true
    r.continuous = true
    r.onresult = (e) => {
      let text = ''
      for (let i = 0; i < e.results.length; i++) text += e.results[i][0].transcript
      cb.current(text.trim())
    }
    r.onerror = (e) => {
      if (e.error === 'not-allowed' || e.error === 'service-not-allowed') setError('O microfone está bloqueado. Libere a permissão no navegador ou responda por texto.')
      else if (e.error === 'no-speech') setError('Não ouvimos nada. Tente de novo ou responda por texto.')
      else if (e.error === 'audio-capture') setError('Nenhum microfone foi encontrado. Você pode responder por texto.')
      else if (e.error === 'network') setError('O serviço de reconhecimento de voz do navegador está sem conexão. Responda por texto.')
      else if (e.error !== 'aborted') setError('Não foi possível ouvir sua voz agora. Responda por texto.')
    }
    r.onend = () => { recRef.current = null; setListening(false) }
    recRef.current = r
    try { r.start(); setListening(true) } catch { recRef.current = null; setError('Não foi possível iniciar o microfone.') }
  }, [])

  useEffect(() => () => { recRef.current?.abort(); recRef.current = null }, [])
  return { supported, listening, error, start, stop }
}

/* ---------- Fala (Gemini TTS com fallback para a voz do navegador) ---------- */

const MAX_CACHE = 8
const cache = new Map<string, string>()
function cachePut(text: string, url: string) {
  cache.set(text, url)
  while (cache.size > MAX_CACHE) {
    const [k, v] = cache.entries().next().value as [string, string]
    cache.delete(k)
    URL.revokeObjectURL(v)
  }
}
/** Libera os áudios em memória (chame ao sair da página). */
export function clearTtsCache() {
  cache.forEach((u) => URL.revokeObjectURL(u))
  cache.clear()
}

let stopCurrent: (() => void) | null = null

export type SpeakState = 'idle' | 'loading' | 'playing' | 'error'

/** Só gera áudio quando `speak` é chamado (clique da pessoa). */
export function useSpeaker() {
  const [state, setState] = useState<SpeakState>('idle')
  const [fallback, setFallback] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const audioRef = useRef<HTMLAudioElement | null>(null)
  const token = useRef(0)

  const halt = useCallback(() => {
    token.current++
    if (audioRef.current) { audioRef.current.pause(); audioRef.current = null }
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) window.speechSynthesis.cancel()
  }, [])

  const stop = useCallback(() => { halt(); setState('idle') }, [halt])

  const browserVoice = useCallback((text: string, my: number) => {
    if (!('speechSynthesis' in window) || typeof SpeechSynthesisUtterance === 'undefined') {
      setState('error'); setError('Não foi possível reproduzir o áudio neste navegador.'); return
    }
    const u = new SpeechSynthesisUtterance(text)
    u.lang = 'pt-BR'
    const voices = window.speechSynthesis.getVoices()
    const v = voices.find((x) => x.lang.toLowerCase().replace('_', '-') === 'pt-br') ?? voices.find((x) => x.lang.toLowerCase().startsWith('pt'))
    if (v) u.voice = v
    u.onend = () => { if (token.current === my) setState('idle') }
    u.onerror = () => { if (token.current === my) { setState('error'); setError('Não foi possível reproduzir o áudio.') } }
    setFallback(true)
    setState('playing')
    window.speechSynthesis.speak(u)
  }, [])

  const speak = useCallback(async (text: string) => {
    const clean = text.trim()
    if (!clean) return
    stopCurrent?.()
    halt()
    const my = token.current
    stopCurrent = stop
    setError(null); setFallback(false); setState('loading')
    let url = cache.get(clean)
    // Sem o aviso aceito, nada é enviado ao Gemini: usa só a voz do navegador.
    if (!url && !hasAiConsent()) { browserVoice(clean, my); return }
    if (!url) {
      try {
        url = await ai.tts(clean.slice(0, 4000))
      } catch (e) {
        if (token.current !== my) return
        if (e instanceof ApiError && e.status === 401) { setState('error'); setError('Sua sessão expirou. Entre novamente.'); return }
        browserVoice(clean, my)
        return
      }
      if (token.current !== my) { URL.revokeObjectURL(url); return }
      cachePut(clean, url)
    }
    const a = new Audio(url)
    audioRef.current = a
    a.onended = () => { if (token.current === my) { audioRef.current = null; setState('idle') } }
    a.onerror = () => { if (token.current === my) { audioRef.current = null; browserVoice(clean, my) } }
    try { await a.play(); if (token.current === my) setState('playing') } catch { if (token.current === my) browserVoice(clean, my) }
  }, [halt, stop, browserVoice])

  useEffect(() => () => { halt() }, [halt])
  return { state, fallback, error, speak, stop }
}
