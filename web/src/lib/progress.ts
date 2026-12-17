import { useCallback, useEffect, useSyncExternalStore } from 'react'
import { api, ApiError } from '../api'

export type ProgressKind = 'module' | 'checklist' | 'interview' | 'test'

export interface ProgressItem {
  kind: ProgressKind
  ref: string
  done: boolean
  payload?: unknown
  updatedAt?: string
}

interface State {
  items: Record<string, ProgressItem>
  status: 'idle' | 'loading' | 'ready' | 'error'
  /** Falha ao carregar. */
  loadError: string | null
  /** Falha ao salvar a última alteração (o estado foi revertido). */
  saveError: string | null
}

const keyOf = (kind: string, ref: string) => `${kind}:${ref}`
let state: State = { items: {}, status: 'idle', loadError: null, saveError: null }
const listeners = new Set<() => void>()
const patchState = (patch: Partial<State>) => {
  state = { ...state, ...patch }
  listeners.forEach((l) => l())
}
const subscribe = (l: () => void) => {
  listeners.add(l)
  return () => {
    listeners.delete(l)
  }
}
const getSnapshot = () => state

const errMsg = (e: unknown, what: string) =>
  e instanceof ApiError && (e.status === 404 || e.status === 405 || e.status === 501)
    ? `O serviço de progresso ainda não está disponível. ${what}`
    : e instanceof ApiError
      ? `${e.message} ${what}`
      : `Ocorreu um erro inesperado. ${what}`

export async function loadProgress(force = false) {
  if (!force && (state.status === 'loading' || state.status === 'ready')) return
  patchState({ status: 'loading', loadError: null })
  try {
    const res = await api.getProgress()
    const items: Record<string, ProgressItem> = {}
    for (const it of res?.items ?? []) items[keyOf(it.kind, it.ref)] = it
    patchState({ items, status: 'ready' })
  } catch (e) {
    patchState({ status: 'error', loadError: errMsg(e, 'Seu progresso não pôde ser carregado agora.') })
  }
}

/** Atualização otimista; reverte e informa se o servidor recusar. */
export async function setProgress(kind: ProgressKind, ref: string, done: boolean, payload?: unknown) {
  const k = keyOf(kind, ref)
  const prev = state.items[k]
  const next: ProgressItem = { kind, ref, done, payload: payload ?? prev?.payload, updatedAt: new Date().toISOString() }
  patchState({ items: { ...state.items, [k]: next }, saveError: null })
  try {
    await api.postProgress({ kind, ref, done, ...(payload !== undefined ? { payload } : {}) })
  } catch (e) {
    const items = { ...state.items }
    if (prev) items[k] = prev
    else delete items[k]
    patchState({ items, saveError: errMsg(e, 'Não foi possível salvar essa alteração; ela foi desfeita.') })
  }
}

/** Limpa o cache (ao sair da conta). */
export function resetProgress() {
  patchState({ items: {}, status: 'idle', loadError: null, saveError: null })
}

export function useProgress() {
  const s = useSyncExternalStore(subscribe, getSnapshot)
  useEffect(() => {
    void loadProgress()
  }, [])
  const isDone = useCallback((kind: ProgressKind, ref: string) => s.items[keyOf(kind, ref)]?.done === true, [s.items])
  const doneRefs = useCallback(
    (kind: ProgressKind) => new Set(Object.values(s.items).filter((i) => i.kind === kind && i.done).map((i) => i.ref)),
    [s.items],
  )
  return {
    loading: s.status === 'idle' || s.status === 'loading',
    loadError: s.loadError,
    saveError: s.saveError,
    isDone,
    doneRefs,
    toggle: (kind: ProgressKind, ref: string, payload?: unknown) =>
      setProgress(kind, ref, !s.items[keyOf(kind, ref)]?.done, payload),
    set: setProgress,
    reload: () => loadProgress(true),
    dismissSaveError: () => patchState({ saveError: null }),
  }
}
