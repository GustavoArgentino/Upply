import { useEffect, useState } from 'react'
import { ai, type AiStatus } from '../../lib/ai'

export type AiAvailability = 'loading' | 'ready' | 'unconfigured' | 'unavailable'

/** Consulta /api/ai/status uma vez. 404/503/rede viram "unavailable" (sem quebrar a página). */
export function useAiStatus(): AiAvailability {
  const [state, setState] = useState<AiAvailability>('loading')
  useEffect(() => {
    let live = true
    ai.status()
      .then((s: AiStatus) => { if (live) setState(s.configured ? 'ready' : 'unconfigured') })
      .catch(() => { if (live) setState('unavailable') })
    return () => { live = false }
  }, [])
  return state
}

export function AiStatusNotice({ state }: { state: AiAvailability }) {
  if (state === 'unconfigured') return <p className="notice" role="status">A IA ainda não foi configurada neste ambiente.</p>
  if (state === 'unavailable') return <p className="notice" role="status">Não foi possível verificar a IA agora. Ela pode estar indisponível; tente novamente mais tarde.</p>
  return null
}
