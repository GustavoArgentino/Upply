export interface Stage {
  name: string
  title: string
  description: string
  /** Rotas internas úteis nesta etapa. */
  links: { to: string; label: string }[]
  /** Ids do checklist que compõem a etapa. */
  tasks: string[]
  /** Ids das aulas que compõem a etapa. */
  modules: string[]
}

export const stages: Stage[] = [
  { name: 'Descubra', title: 'Conheça o que você já traz', description: 'Mapeie interesses, habilidades e o que quer explorar.',
    links: [{ to: '/perfil', label: 'Meu perfil' }, { to: '/glossario', label: 'Glossário' }], tasks: ['skills'], modules: [] },
  { name: 'Prepare-se', title: 'Organize sua apresentação', description: 'Construa um currículo verdadeiro e descubra como falar de você.',
    links: [{ to: '/curriculo', label: 'Currículo' }], tasks: ['resume', 'intro'], modules: ['communication', 'email'] },
  { name: 'Pratique', title: 'Treine no seu ritmo', description: 'Pratique apresentações e conversas, e aprenda com cada tentativa.',
    links: [{ to: '/desenvolvimento/emotional', label: 'Lidar com o nervosismo' }], tasks: ['interview'], modules: ['emotional'] },
  { name: 'Desenvolva-se', title: 'Aprenda habilidades para o trabalho', description: 'Explore conteúdos curtos e transforme ideias em prática.',
    links: [{ to: '/desenvolvimento', label: 'Aulas' }], tasks: ['workplace'], modules: ['teamwork', 'proactivity', 'posture', 'growth'] },
  { name: 'Conquiste', title: 'Busque oportunidades com segurança', description: 'Organize sua busca e prepare suas candidaturas com calma.',
    links: [{ to: '/checklist', label: 'Checklist' }], tasks: ['opportunities', 'recruiter'], modules: ['organization', 'firstday'] },
]
