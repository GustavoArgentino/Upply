import { ApiError, request } from '../api'

export type JobType = 'apprenticeship' | 'internship' | 'full_time' | 'part_time' | 'any'
export type JobModality = 'remote' | 'onsite' | 'hybrid' | 'any'

export interface JobResult {
  id: string
  title: string
  employer: string
  logo: string | null
  location: string
  type: string
  modality: string
  postedAt: string | null
  postedText: string | null
  applyUrl: string
  source: string
  snippet: string
  salary: string | null
}

export interface SearchParams {
  query: string
  location?: string
  type?: JobType
  modality?: JobModality
  cursor?: string
}

export interface SearchResponse {
  results: JobResult[]
  nextCursor: string | null
  cached: boolean
}

export interface SavedJob {
  id: string
  externalId: string
  title: string
  company: string | null
  location: string | null
  url: string
  source: string | null
  savedAt: string
}

export interface SaveInput {
  externalId: string
  title: string
  company?: string
  location?: string
  url: string
  source?: string
}

export const SAVED_LIMIT_MSG = 'Você atingiu o limite de 100 vagas salvas. Remova alguma para salvar outra.'
export const UNAVAILABLE_MSG = 'A busca de vagas não está disponível no momento. Tente novamente mais tarde.'

export const jobs = {
  status: () => request<{ configured: boolean; remaining: number | null }>('/api/opportunities/status'),
  search: (p: SearchParams) =>
    request<SearchResponse>('/api/opportunities/search', { method: 'POST', body: JSON.stringify(p) }),
  listSaved: () => request<SavedJob[]>('/api/jobs/saved'),
  save: (j: SaveInput) => request<SavedJob>('/api/jobs/saved', { method: 'POST', body: JSON.stringify(j) }),
  remove: (id: string) => request<void>(`/api/jobs/saved/${encodeURIComponent(id)}`, { method: 'DELETE' }),
}

/** Mensagem clara por status, sem nunca inventar vagas. */
export function jobsErrorMessage(e: unknown): string {
  if (e instanceof ApiError) {
    if (e.status === 503 || e.status === 404) return UNAVAILABLE_MSG
    if (e.status === 429) return 'O limite de buscas foi atingido. Tente novamente mais tarde.'
    if (e.status === 409) return SAVED_LIMIT_MSG
    if (e.status === 401) return 'Sua sessão expirou. Entre novamente.'
    if (e.status === 400 || e.status === 422) return 'Confira os campos da busca e tente de novo.'
    return e.message
  }
  return 'Não foi possível concluir a ação. Verifique sua conexão.'
}

const TYPE_LABELS: Record<string, string> = {
  apprenticeship: 'Jovem aprendiz',
  internship: 'Estágio',
  full_time: 'Tempo integral',
  part_time: 'Meio período',
}
const MODALITY_LABELS: Record<string, string> = {
  remote: 'Remoto',
  onsite: 'Presencial',
  hybrid: 'Híbrido',
}

export const typeLabel = (t: string) => TYPE_LABELS[t] ?? null
export const modalityLabel = (m: string) => MODALITY_LABELS[m] ?? null

export const isHttps = (u: string | null | undefined): u is string => typeof u === 'string' && u.startsWith('https://')

export function relativeDate(iso: string | null, now = Date.now()): string | null {
  if (!iso) return null
  const t = Date.parse(iso)
  if (Number.isNaN(t)) return null
  const days = Math.floor((now - t) / 86400000)
  if (days <= 0) return 'hoje'
  if (days === 1) return 'ontem'
  if (days < 30) return `há ${days} dias`
  const months = Math.floor(days / 30)
  if (months < 12) return months === 1 ? 'há 1 mês' : `há ${months} meses`
  const years = Math.floor(days / 365)
  return years <= 1 ? 'há 1 ano' : `há ${years} anos`
}
