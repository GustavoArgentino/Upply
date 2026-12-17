import type { ProfileDto, User } from '../api'

export type TemplateId = 'classico' | 'moderno' | 'minimalista'

export const TEMPLATES: { id: TemplateId; label: string; desc: string }[] = [
  { id: 'classico', label: 'Clássico', desc: 'Centralizado, com fonte com serifa. Tradicional e sóbrio.' },
  { id: 'moderno', label: 'Moderno', desc: 'Cabeçalho colorido e títulos em destaque.' },
  { id: 'minimalista', label: 'Minimalista', desc: 'Limpo e leve, com bastante espaço em branco.' },
]

export const PALETTE: { hex: string; name: string }[] = [
  { hex: '#861bee', name: 'Roxo Upply' },
  { hex: '#1d4ed8', name: 'Azul' },
  { hex: '#0f766e', name: 'Verde-água' },
  { hex: '#15803d', name: 'Verde' },
  { hex: '#c2410c', name: 'Laranja' },
  { hex: '#be123c', name: 'Vermelho' },
  { hex: '#334155', name: 'Grafite' },
]

export const DEFAULT_ACCENT = '#861bee'
export const HEX_RE = /^#[0-9a-fA-F]{6}$/
export const MAX_RESUMES = 5
export const MAX_CONTENT_BYTES = 64 * 1024
export const MAX_TITLE = 120

export interface EducationItem { id: string; institution: string; course: string; level: string; start: string; end: string }
export interface ExperienceItem { id: string; role: string; company: string; start: string; end: string; description: string }
export interface LanguageItem { id: string; name: string; level: string }
export interface CourseItem { id: string; name: string; institution: string; year: string; hours: string }

export interface ResumeContent {
  version: 1
  personal: { name: string; email: string; phone: string; city: string; links: string[] }
  summary: string
  education: EducationItem[]
  noExperience: boolean
  experiences: ExperienceItem[]
  skills: string[]
  languages: LanguageItem[]
  courses: CourseItem[]
}

export interface ResumeSummary { id: string | number; title: string; template: TemplateId; accentColor: string; updatedAt: string }
export interface ResumeInput { title: string; template: TemplateId; accentColor: string; content: ResumeContent }
export interface Resume extends ResumeSummary { content: ResumeContent }

let counter = 0
export function newId(): string {
  counter += 1
  try {
    if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) return crypto.randomUUID()
  } catch { /* ignora */ }
  return `i${Date.now().toString(36)}${counter}${Math.random().toString(36).slice(2, 6)}`
}

export function emptyContent(): ResumeContent {
  return {
    version: 1,
    personal: { name: '', email: '', phone: '', city: '', links: [] },
    summary: '', education: [], noExperience: false, experiences: [], skills: [], languages: [], courses: [],
  }
}

export const LIMITS = { education: 10, experiences: 15, skills: 30, languages: 10, courses: 15, links: 5 }

const s = (v: unknown, max = 500) => (typeof v === 'string' ? v.slice(0, max) : '')
const objs = (v: unknown, max: number): Record<string, unknown>[] =>
  Array.isArray(v) ? v.filter((x): x is Record<string, unknown> => !!x && typeof x === 'object').slice(0, max) : []
const strs = (v: unknown, max: number, len: number): string[] =>
  Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string').slice(0, max).map((x) => x.slice(0, len)) : []

/** Aceita qualquer coisa vinda do servidor e devolve um conteúdo bem formado. */
export function normalizeContent(raw: unknown): ResumeContent {
  let r = raw
  if (typeof r === 'string') {
    try { r = JSON.parse(r) } catch { r = null }
  }
  const c = (r && typeof r === 'object' ? r : {}) as Record<string, unknown>
  const p = (c.personal && typeof c.personal === 'object' ? c.personal : {}) as Record<string, unknown>
  return {
    version: 1,
    personal: { name: s(p.name, 120), email: s(p.email, 160), phone: s(p.phone, 40), city: s(p.city, 100), links: strs(p.links, LIMITS.links, 200) },
    summary: s(c.summary, 1200),
    education: objs(c.education, LIMITS.education).map((e) => ({
      id: s(e.id, 60) || newId(), institution: s(e.institution, 150), course: s(e.course, 150), level: s(e.level, 80), start: s(e.start, 30), end: s(e.end, 30),
    })),
    noExperience: c.noExperience === true,
    experiences: objs(c.experiences, LIMITS.experiences).map((e) => ({
      id: s(e.id, 60) || newId(), role: s(e.role, 120), company: s(e.company, 120), start: s(e.start, 30), end: s(e.end, 30), description: s(e.description, 1200),
    })),
    skills: strs(c.skills, LIMITS.skills, 60),
    languages: objs(c.languages, LIMITS.languages).map((e) => ({ id: s(e.id, 60) || newId(), name: s(e.name, 60), level: s(e.level, 60) })),
    courses: objs(c.courses, LIMITS.courses).map((e) => ({
      id: s(e.id, 60) || newId(), name: s(e.name, 150), institution: s(e.institution, 150), year: s(e.year, 30), hours: s(e.hours, 30),
    })),
  }
}

export function normalizeTemplate(t: unknown): TemplateId {
  return t === 'moderno' || t === 'minimalista' ? t : 'classico'
}

export function contentBytes(c: ResumeContent): number {
  return new TextEncoder().encode(JSON.stringify(c)).length
}

const EDU_LEVELS: Record<string, string> = {
  'Ensino médio cursando': 'Ensino médio',
  'Ensino médio completo': 'Ensino médio',
  'Ensino técnico': 'Ensino técnico',
  'Ensino superior cursando': 'Ensino superior',
  'Ensino superior completo': 'Ensino superior',
  'Ensino fundamental': 'Ensino fundamental',
}

/** Conteúdo inicial de um currículo novo, com dados da conta e do questionário. */
export function buildPrefill(user: Partial<User> | null, profile: Partial<ProfileDto> | null): ResumeContent {
  const c = emptyContent()
  const extra = (profile?.extra && typeof profile.extra === 'object' ? profile.extra : {}) as Record<string, unknown>
  const extraName = typeof extra.name === 'string' ? extra.name.trim() : ''
  c.personal.name = (user?.name || extraName || '').slice(0, 120)
  c.personal.email = (user?.email || '').slice(0, 160)
  if (profile) {
    const education = profile.education ?? ''
    const course = profile.course ?? ''
    if (education || course) {
      const done = /completo/i.test(education)
      c.education.push({
        id: newId(), institution: '', course: course.slice(0, 150),
        level: (EDU_LEVELS[education] ?? (education.startsWith('Outro') ? '' : education)).slice(0, 80),
        start: '', end: done ? '' : 'Em andamento',
      })
    }
    c.skills = strs(profile.skills, LIMITS.skills, 60)
    const interests = strs(profile.interests, 10, 80).filter((x) => !x.startsWith('Ainda'))
    const custom = strs(extra.customInterests, 10, 80)
    const all = [...interests, ...custom].slice(0, 3)
    if (all.length) {
      const lista = all.length === 1 ? all[0] : `${all.slice(0, -1).join(', ')} e ${all[all.length - 1]}`
      c.summary = `Pessoa dedicada e com vontade de aprender, interessada em ${lista.toLowerCase()}. Busco uma oportunidade para aplicar o que estudo e crescer profissionalmente.`
    }
    if (typeof profile.experience === 'string' && profile.experience.startsWith('Ainda não')) c.noExperience = true
  }
  return c
}

export const NO_EXPERIENCE_IDEAS = [
  'Projeto escolar ou trabalho em grupo',
  'Trabalho voluntário',
  'Ajuda em negócio da família',
  'Curso ou oficina',
  'Atividade em grupo, esporte ou igreja',
  'Projeto pessoal',
]
