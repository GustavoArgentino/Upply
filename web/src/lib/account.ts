import { ApiError, request } from '../api'
import { resetProgress } from './progress'

/** Mensagens claras para os erros comuns de /api/account. */
export function accountError(e: unknown, action: 'export' | 'delete'): string {
  const nothing = action === 'delete' ? ' Nada foi apagado.' : ''
  if (e instanceof ApiError) {
    if (e.status === 0) return `Não foi possível conectar ao servidor. Verifique sua conexão e tente de novo.${nothing}`
    if (e.status === 401) return `Sua sessão expirou. Entre de novo e tente outra vez.${nothing}`
    if (e.status === 404 || e.status === 405 || e.status === 501 || e.status === 503)
      return `Este recurso ainda não está disponível no servidor. Tente novamente mais tarde.${nothing}`
    return `${e.message}${nothing}`
  }
  return `Ocorreu um erro inesperado. Tente novamente.${nothing}`
}

/** Busca os dados da conta e dispara o download de upply-meus-dados.json. */
export async function downloadMyData(): Promise<void> {
  let res: Response
  try {
    res = await fetch('/api/account/export', { credentials: 'include' })
  } catch {
    throw new ApiError(0, 'Não foi possível conectar ao servidor.')
  }
  if (!res.ok) throw new ApiError(res.status, res.status >= 500 ? 'O servidor está com problemas. Tente novamente em instantes.' : `Erro inesperado (${res.status}).`)
  const blob = await res.blob()
  const url = URL.createObjectURL(new Blob([blob], { type: 'application/json' }))
  try {
    const a = document.createElement('a')
    a.href = url
    a.download = 'upply-meus-dados.json'
    document.body.appendChild(a)
    a.click()
    a.remove()
  } finally {
    setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
}

export const deleteAccount = () => request<void>('/api/account', { method: 'DELETE' })

/** Remove do navegador tudo o que a Upply guardou (chaves "upply.") e zera o progresso em memória. */
export function clearLocalData() {
  for (const store of ['localStorage', 'sessionStorage'] as const) {
    try {
      const s = window[store]
      const keys: string[] = []
      for (let i = 0; i < s.length; i++) {
        const k = s.key(i)
        if (k && k.startsWith('upply.')) keys.push(k)
      }
      keys.forEach((k) => s.removeItem(k))
    } catch {
      /* armazenamento indisponível: nada a limpar */
    }
  }
  resetProgress()
}

// Aviso "conta excluída" mostrado na landing (estado em memória).
let deletedNotice = false
const listeners = new Set<() => void>()
export const subscribeDeletedNotice = (l: () => void) => {
  listeners.add(l)
  return () => {
    listeners.delete(l)
  }
}
export const getDeletedNotice = () => deletedNotice
export function setDeletedNotice(v: boolean) {
  if (deletedNotice === v) return
  deletedNotice = v
  listeners.forEach((l) => l())
}
