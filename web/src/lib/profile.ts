import type { ProfileDto } from '../api'

export interface Answers {
  name: string
  ageRange: string
  education: string
  course: string
  interests: string[]
  customInterests: string[]
  experience: string
  experienceOther: string
  seeking: string[]
  seekingOther: string
  selection: string
  hasResume: string
  resumeKnowledge: string
  interviewReady: string
  difficulties: string[]
  difficultiesOther: string
  skills: string[]
  skillsOther: string
  learnNow: string[]
  learnNowOther: string
  goal: string
}

export type OtherKey = 'experienceOther' | 'seekingOther' | 'difficultiesOther' | 'skillsOther' | 'learnNowOther'

export const blankAnswers: Answers = {
  name: '', ageRange: '', education: '', course: '', interests: [], customInterests: [],
  experience: '', experienceOther: '', seeking: [], seekingOther: '', selection: '', hasResume: '',
  resumeKnowledge: '', interviewReady: '', difficulties: [], difficultiesOther: '', skills: [],
  skillsOther: '', learnNow: [], learnNowOther: '', goal: '',
}

export const STEPS = [
  { title: 'Seu ponto de partida', subtitle: 'Conte um pouco sobre você. O nome é opcional.', fields: ['ageRange', 'education', 'course', 'interests'] },
  { title: 'Sua experiência', subtitle: 'Vamos entender o momento da sua busca.', fields: ['experience', 'seeking', 'selection', 'hasResume'] },
  { title: 'Sua preparação', subtitle: 'O que já está encaminhado e onde você quer apoio?', fields: ['resumeKnowledge', 'interviewReady', 'difficulties', 'skills'] },
  { title: 'O que vem pela frente', subtitle: 'Suas respostas ajudam a montar um plano que combina com você.', fields: ['learnNow', 'goal'] },
] as const

export const LABELS: Record<string, string> = {
  ageRange: 'Qual é a sua faixa etária?',
  education: 'Qual é o seu nível de escolaridade?',
  course: 'Qual é seu curso ou área de estudo?',
  interests: 'Quais áreas de estudo ou trabalho despertam seu interesse?',
  experience: 'Você já teve alguma experiência profissional?',
  seeking: 'Que tipo de oportunidade está buscando?',
  selection: 'Você já participou de algum processo seletivo?',
  hasResume: 'Você já possui um currículo?',
  resumeKnowledge: 'Qual é seu nível de conhecimento sobre elaboração de currículos?',
  interviewReady: 'Você se sente preparado(a) para participar de uma entrevista?',
  difficulties: 'Quais são suas maiores dificuldades na busca por uma oportunidade?',
  skills: 'Quais habilidades gostaria de desenvolver?',
  learnNow: 'O que considera mais importante aprender neste momento?',
  goal: 'Qual é seu principal objetivo profissional?',
}

export const multiOptions: Record<string, string[]> = {
  interests: ['Tecnologia', 'Administração', 'Comunicação', 'Saúde', 'Educação', 'Design e criatividade', 'Engenharia', 'Comércio e atendimento', 'Ainda estou explorando'],
  seeking: ['Jovem aprendiz', 'Estágio', 'Primeiro emprego', 'Ainda estou explorando'],
  difficulties: ['Não tenho experiência', 'Não sei montar meu currículo', 'Tenho dificuldade em entrevistas', 'Não sei onde procurar vagas', 'Tenho dificuldade para falar das minhas habilidades', 'Não sei como abordar recrutadores', 'Conciliar busca e estudos', 'Ainda estou descobrindo'],
  skills: ['Comunicação', 'Trabalho em equipe', 'Organização', 'Autoconfiança', 'Ferramentas digitais', 'Resolução de problemas', 'Escrita profissional', 'Liderança', 'Gestão do tempo'],
  learnNow: ['Montar meu currículo', 'Me preparar para entrevistas', 'Encontrar oportunidades', 'Descobrir meus interesses', 'Desenvolver habilidades profissionais', 'Me comunicar com recrutadores'],
}

export const selectOptions: Record<string, string[]> = {
  ageRange: ['14 a 15', '16 a 17', '18 a 20', '21 a 24', '25 ou mais', 'Prefiro não informar'],
  education: ['Ensino fundamental', 'Ensino médio cursando', 'Ensino médio completo', 'Ensino técnico', 'Ensino superior cursando', 'Ensino superior completo', 'Outro / prefiro explicar'],
  experience: ['Ainda não tive experiência profissional', 'Já fiz estágio', 'Já fui jovem aprendiz', 'Já trabalhei formalmente', 'Experiência informal ou voluntária'],
  selection: ['Sim, já participei', 'Ainda não', 'Não tenho certeza'],
  hasResume: ['Sim, está atualizado', 'Sim, mas preciso atualizar', 'Ainda não tenho'],
  resumeKnowledge: ['Sei montar com segurança', 'Conheço o básico', 'Preciso de orientação'],
  interviewReady: ['Sim, me sinto preparado(a)', 'Mais ou menos', 'Ainda não me sinto preparado(a)'],
}

export const OTHER_FIELDS: { question: string; key: OtherKey; label: string; placeholder: string; rows: number }[] = [
  { question: 'experience', key: 'experienceOther', label: 'Quer contar outra experiência ou acrescentar detalhes?', placeholder: 'Ex.: participei de um projeto voluntário ou ajudei em um negócio da família…', rows: 2 },
  { question: 'seeking', key: 'seekingOther', label: 'Não encontrou o tipo de oportunidade? Escreva aqui', placeholder: 'Ex.: trabalho temporário, meio período, remoto…', rows: 2 },
  { question: 'difficulties', key: 'difficultiesOther', label: 'Outra dificuldade ou situação que gostaria de explicar', placeholder: 'Conte com suas palavras o que está tornando a busca mais difícil…', rows: 2 },
  { question: 'skills', key: 'skillsOther', label: 'Outra habilidade que gostaria de desenvolver', placeholder: 'Ex.: aprender a usar planilhas ou falar em público…', rows: 2 },
  { question: 'learnNow', key: 'learnNowOther', label: 'Outro assunto que considera importante aprender', placeholder: 'Escreva o que gostaria de aprender agora…', rows: 2 },
]

const OTHER_MAX = 400
const str = (v: unknown, max = 300) => (typeof v === 'string' ? v.slice(0, max) : '')
const arr = (v: unknown) => (Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string') : [])

/** Converte a resposta do backend em respostas do formulário. */
export function fromDto(dto: Partial<ProfileDto> | null | undefined, accountName: string): { answers: Answers; step: number } {
  const d = dto ?? {}
  const x = (d.extra && typeof d.extra === 'object' ? d.extra : {}) as Record<string, unknown>
  const a: Answers = {
    ...blankAnswers,
    name: str(x.name, 100) || accountName,
    ageRange: d.ageRange ?? '', education: d.education ?? '', course: d.course ?? '',
    interests: arr(d.interests), customInterests: arr(x.customInterests),
    experience: d.experience ?? '', experienceOther: str(x.experienceOther, OTHER_MAX),
    seeking: arr(d.seeking), seekingOther: str(x.seekingOther, OTHER_MAX),
    selection: d.selection ?? '', hasResume: d.hasResume ?? '',
    resumeKnowledge: d.resumeKnowledge ?? '', interviewReady: d.interviewReady ?? '',
    difficulties: arr(d.difficulties), difficultiesOther: str(x.difficultiesOther, OTHER_MAX),
    skills: arr(d.skills), skillsOther: str(x.skillsOther, OTHER_MAX),
    learnNow: arr(d.learnNow), learnNowOther: str(x.learnNowOther, OTHER_MAX),
    goal: d.goal ?? '',
  }
  const s = typeof x.step === 'number' ? Math.floor(x.step) : 0
  return { answers: a, step: Math.min(Math.max(s, 0), STEPS.length - 1) }
}

const nz = (s: string) => (s.trim() ? s.trim().slice(0, 300) : null)
const list = (a: string[]) => a.slice(0, 30).map((s) => s.slice(0, 100))

/** Monta o corpo do PUT /api/profile. */
export function toDto(a: Answers, completed: boolean, step: number): ProfileDto {
  return {
    ageRange: nz(a.ageRange), education: nz(a.education), course: nz(a.course),
    experience: nz(a.experience), selection: nz(a.selection), hasResume: nz(a.hasResume),
    resumeKnowledge: nz(a.resumeKnowledge), interviewReady: nz(a.interviewReady), goal: nz(a.goal),
    interests: list(a.interests), seeking: list(a.seeking), difficulties: list(a.difficulties),
    skills: list(a.skills), learnNow: list(a.learnNow),
    extra: {
      name: a.name.trim().slice(0, 100),
      customInterests: list(a.customInterests),
      experienceOther: a.experienceOther.trim(), seekingOther: a.seekingOther.trim(),
      difficultiesOther: a.difficultiesOther.trim(), skillsOther: a.skillsOther.trim(),
      learnNowOther: a.learnNowOther.trim(),
      step,
    },
    onboardingCompleted: completed,
  }
}
