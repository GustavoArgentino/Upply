import { request, ApiError } from '../api'
import { normalizeContent, normalizeTemplate, HEX_RE, DEFAULT_ACCENT, MAX_RESUMES } from './resume'
import type { Resume, ResumeInput, ResumeSummary } from './resume'

const BASE = '/api/resumes'

function fixSummary(r: ResumeSummary): ResumeSummary {
  return { ...r, title: r.title || 'Currículo sem título', template: normalizeTemplate(r.template), accentColor: HEX_RE.test(r.accentColor) ? r.accentColor : DEFAULT_ACCENT }
}
function fixResume(r: Resume): Resume {
  return { ...fixSummary(r), content: normalizeContent(r.content) }
}

export async function listResumes(): Promise<ResumeSummary[]> {
  const r = await request<ResumeSummary[]>(BASE)
  return Array.isArray(r) ? r.map(fixSummary) : []
}
export async function getResume(id: string | number): Promise<Resume> {
  return fixResume(await request<Resume>(`${BASE}/${encodeURIComponent(String(id))}`))
}
export async function createResume(body: ResumeInput): Promise<Resume> {
  return fixResume(await request<Resume>(BASE, { method: 'POST', body: JSON.stringify(body) }))
}
export async function updateResume(id: string | number, body: ResumeInput): Promise<Resume | undefined> {
  const r = await request<Resume | undefined>(`${BASE}/${encodeURIComponent(String(id))}`, { method: 'PUT', body: JSON.stringify(body) })
  return r && typeof r === 'object' ? fixResume(r) : undefined
}
export async function deleteResume(id: string | number): Promise<void> {
  await request<void>(`${BASE}/${encodeURIComponent(String(id))}`, { method: 'DELETE' })
}

/** Mensagem amigável para qualquer erro do módulo de currículos. */
export function resumeError(e: unknown, action: 'load' | 'save' | 'delete' = 'load'): string {
  if (e instanceof ApiError) {
    if (e.status === 409) return `Você atingiu o limite de ${MAX_RESUMES} currículos`
    if (e.status === 404) return action === 'load'
      ? 'Não encontramos esse currículo (ou o serviço de currículos ainda não está disponível). Tente novamente em instantes.'
      : 'Esse currículo não existe mais. Volte à lista e atualize.'
    if (e.status === 413) return 'O currículo ficou grande demais. Resuma alguns textos e tente de novo.'
    return e.message
  }
  return 'Ocorreu um erro inesperado. Tente novamente.'
}
