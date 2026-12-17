export interface CheckItem {
  id: string
  label: string
  hint: string
}

export const checklistItems: CheckItem[] = [
  { id: 'resume', label: 'Tenho um currículo atualizado', hint: 'Um currículo claro pode incluir seus estudos, projetos e habilidades.' },
  { id: 'opportunities', label: 'Sei onde procurar oportunidades', hint: 'Use plataformas oficiais e confira cada anúncio.' },
  { id: 'skills', label: 'Conheço minhas principais habilidades', hint: 'Pense em exemplos reais que mostrem o que você sabe fazer.' },
  { id: 'intro', label: 'Sei me apresentar profissionalmente', hint: 'Você pode praticar uma apresentação curta e autêntica.' },
  { id: 'interview', label: 'Já pratiquei uma entrevista', hint: 'Treinar ajuda a organizar ideias — não é preciso decorar.' },
  { id: 'workplace', label: 'Conheço comportamentos esperados no trabalho', hint: 'Respeito, curiosidade e responsabilidade são bons pontos de partida.' },
  { id: 'recruiter', label: 'Sei me comunicar com recrutadores', hint: 'Mensagens curtas e cordiais ajudam a explicar seu objetivo.' },
]

export const getCheckItem = (id: string) => checklistItems.find((c) => c.id === id)
