export interface User {
  id: string | number
  email: string
  name: string
  pictureUrl?: string | null
}

export interface ProfileDto {
  ageRange: string | null
  education: string | null
  course: string | null
  experience: string | null
  selection: string | null
  hasResume: string | null
  resumeKnowledge: string | null
  interviewReady: string | null
  goal: string | null
  interests: string[]
  seeking: string[]
  difficulties: string[]
  skills: string[]
  learnNow: string[]
  extra: Record<string, unknown>
  onboardingCompleted: boolean
}

export interface Health {
  bff: string
  core: string
  ai: string
  opportunities: string
}

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

const SAFE = new Set(['GET', 'HEAD', 'OPTIONS'])

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  // O BFF exige este cabeçalho em toda requisição que altera estado.
  if (!SAFE.has(method)) headers.set('X-Upply-Client', 'web')
  if (init.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')
  let res: Response
  try {
    res = await fetch(path, { ...init, method, headers, credentials: 'include' })
  } catch {
    throw new ApiError(0, 'Não foi possível conectar ao servidor. Verifique sua conexão.')
  }
  if (!res.ok) {
    const msg =
      res.status === 401 ? 'Sessão não autenticada.'
      : res.status === 403 ? 'Requisição não permitida pelo servidor.'
      : res.status === 400 || res.status === 422 ? 'Dados inválidos. Confira os campos e tente novamente.'
      : res.status >= 500 ? 'O servidor está com problemas. Tente novamente em instantes.'
      : `Erro inesperado (${res.status}).`
    throw new ApiError(res.status, msg)
  }
  if (res.status === 204) return undefined as T
  const text = await res.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export const api = {
  health: () => request<Health>('/api/health'),
  me: () => request<User>('/api/me'),
  devLogin: (email: string, name: string) =>
    request<User>('/api/auth/dev-login', { method: 'POST', body: JSON.stringify({ email, name }) }),
  getProfile: () => request<ProfileDto>('/api/profile'),
  putProfile: (p: ProfileDto) => request<ProfileDto | undefined>('/api/profile', { method: 'PUT', body: JSON.stringify(p) }),
  logout: () => request<void>('/api/auth/logout', { method: 'POST' }),
  getProgress: () => request<ProgressResponse>('/api/progress'),
  postProgress: (b: ProgressWrite) =>
    request<unknown>('/api/progress', { method: 'POST', body: JSON.stringify(b) }),
}

export interface ProgressWrite {
  kind: 'module' | 'checklist' | 'interview' | 'test'
  ref: string
  done: boolean
  payload?: unknown
}

export interface ProgressResponse {
  items: { kind: ProgressWrite['kind']; ref: string; done: boolean; payload?: unknown; updatedAt?: string }[]
}
