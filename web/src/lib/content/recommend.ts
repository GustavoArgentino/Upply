import type { Answers } from '../profile'
import { getModule } from './modules'

export interface Recommendation {
  key: string
  title: string
  description: string
  to: string
  /** Explicação em linguagem simples de por que esta sugestão aparece. */
  reason: string
}

const lower = (s: string) => s.toLocaleLowerCase('pt-BR')

const SKILL_TO_MODULE: Record<string, string> = {
  'Comunicação': 'communication',
  'Trabalho em equipe': 'teamwork',
  'Organização': 'organization',
  'Gestão do tempo': 'organization',
  'Autoconfiança': 'emotional',
  'Liderança': 'proactivity',
  'Resolução de problemas': 'proactivity',
  'Escrita profissional': 'email',
}

/**
 * Regras simples e explicáveis. Cada sugestão carrega o motivo (`reason`).
 * Aulas já concluídas são omitidas. Não promete resultado de seleção.
 */
export function recommend(a: Answers, doneModules: Set<string>, limit = 4): Recommendation[] {
  const out: Recommendation[] = []
  const seen = new Set<string>()
  const add = (r: Recommendation) => {
    if (seen.has(r.key)) return
    seen.add(r.key)
    out.push(r)
  }
  const mod = (id: string, reason: string) => {
    const m = getModule(id)
    if (!m || doneModules.has(id)) return
    add({ key: `m:${id}`, title: m.title, description: m.description, to: `/desenvolvimento/${id}`, reason })
  }

  const diff = a.difficulties
  const noExperience =
    diff.includes('Não tenho experiência') || a.experience === 'Ainda não tive experiência profissional'

  if (a.hasResume === 'Ainda não tenho') {
    add({ key: 'resume', title: 'Monte seu currículo', description: 'Organize estudos, projetos e habilidades, mesmo sem experiência formal.', to: '/curriculo', reason: 'Você disse que ainda não tem currículo.' })
  } else if (a.hasResume === 'Sim, mas preciso atualizar' || a.resumeKnowledge === 'Preciso de orientação' || diff.includes('Não sei montar meu currículo')) {
    add({ key: 'resume', title: 'Revise seu currículo', description: 'Atualize ou monte seu currículo com orientação passo a passo.', to: '/curriculo', reason: 'Você indicou que quer atualizar ou precisa de apoio com o currículo.' })
  }

  if (noExperience) {
    mod('posture', 'Você marcou que ainda não tem experiência: postura profissional é algo que você já pode mostrar.')
    mod('proactivity', 'Você marcou que ainda não tem experiência: iniciativa e vontade de aprender contam muito.')
  }
  if (a.interviewReady === 'Ainda não me sinto preparado(a)' || a.interviewReady === 'Mais ou menos' || diff.includes('Tenho dificuldade em entrevistas')) {
    mod('emotional', 'Você disse que a entrevista ainda é um desafio.')
    mod('communication', 'Saber se apresentar ajuda a ganhar segurança em conversas.')
  }
  if (diff.includes('Tenho dificuldade para falar das minhas habilidades')) mod('communication', 'Você quer falar melhor das suas habilidades.')
  if (diff.includes('Não sei como abordar recrutadores')) mod('email', 'Você quer aprender a abordar recrutadores.')
  if (diff.includes('Não sei onde procurar vagas')) {
    mod('organization', 'Uma rotina de busca ajuda quando você não sabe por onde começar.')
    add({ key: 'checklist', title: 'Veja o checklist de preparação', description: 'Inclui um passo sobre onde procurar oportunidades com segurança.', to: '/checklist', reason: 'Você disse que não sabe onde procurar vagas.' })
  }
  if (diff.includes('Conciliar busca e estudos')) mod('organization', 'Você quer conciliar a busca com os estudos.')

  for (const s of a.skills) {
    const id = SKILL_TO_MODULE[s]
    if (id) mod(id, `Você quer desenvolver: ${lower(s)}.`)
  }

  // Fallback: próxima aula pendente, na ordem do conteúdo.
  if (!out.length) {
    const next = ['communication', 'teamwork', 'emotional', 'proactivity', 'posture', 'organization', 'email', 'firstday', 'growth'].find((id) => !doneModules.has(id))
    if (next) mod(next, 'Uma boa aula para começar no seu ritmo.')
    else add({ key: 'journey', title: 'Revisite sua jornada', description: 'Você concluiu todas as aulas. Veja o que ainda falta no checklist.', to: '/jornada', reason: 'Você já percorreu bastante coisa.' })
  }
  return out.slice(0, limit)
}
