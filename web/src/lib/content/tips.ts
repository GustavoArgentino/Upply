export type TipKey = 'inicio' | 'jornada' | 'curriculo' | 'desenvolvimento' | 'aula' | 'checklist' | 'glossario' | 'perfil' | 'assistente' | 'comunicacao' | 'oportunidades'

export interface TipSet {
  title: string
  tips: string[]
  image: TipImage
}

export interface TipImage {
  src: string
  alt: string
  /** Mantém rostos dentro do recorte 4:3. */
  position: string
}

const IMG = {
  conquista: { src: '/img/primeira-conquista.jpg', alt: 'Jovem comemorando com o punho fechado ao olhar uma boa notícia no celular', position: '40% 30%' },
  escadaria: { src: '/img/grupo-escadaria.jpg', alt: 'Cinco jovens sorrindo e conversando sentados em uma escadaria', position: '55% 35%' },
  entrevista: { src: '/img/entrevista.jpg', alt: 'Jovem sorrindo durante uma conversa de entrevista com uma recrutadora', position: '72% 30%' },
  equipe: { src: '/img/equipe-estudando.jpg', alt: 'Quatro jovens sorrindo enquanto estudam juntos em volta de um notebook', position: '50% 30%' },
  conversa: { src: '/img/conversa-ao-ar-livre.jpg', alt: 'Jovens conversando ao ar livre; uma delas segura um caderno roxo', position: '45% 30%' },
} satisfies Record<string, TipImage>

export const TIPS: Record<TipKey, TipSet> = {
  inicio: {
    title: 'Para começar com calma',
    tips: [
      'Escolha uma coisa pequena para fazer hoje. Constância vale mais que pressa.',
      'Você pode voltar quando quiser: seu progresso fica guardado.',
    ],
    image: IMG.conquista,
  },
  jornada: {
    title: 'Um passo de cada vez',
    tips: [
      'Olhe só a próxima etapa. O caminho todo fica mais leve assim.',
      'Se uma etapa parecer difícil, volte nela depois. Isso faz parte do processo.',
      'Comemore o que já concluiu, mesmo que pareça pouco.',
    ],
    image: IMG.escadaria,
  },
  curriculo: {
    title: 'Dicas para o currículo',
    tips: [
      'Prefira uma página só, com o que for mais relevante para a vaga.',
      'Conte resultados: o que você fez e o que mudou por causa disso.',
      'Revise a ortografia e peça para alguém de confiança ler.',
      'Use um e-mail profissional, de preferência com o seu nome.',
    ],
    image: IMG.entrevista,
  },
  desenvolvimento: {
    title: 'Como aproveitar as aulas',
    tips: [
      'Reserve 15 minutos por dia. Pouco tempo, com regularidade, já ajuda.',
      'Escolha o tema que mais combina com a vaga que você quer agora.',
    ],
    image: IMG.equipe,
  },
  aula: {
    title: 'Durante a aula',
    tips: [
      'Escreva as respostas com as suas palavras, do seu jeito.',
      'Use exemplos reais da sua vida: escola, família, trabalhos e projetos.',
      'Não existe resposta perfeita. Treinar é o que importa.',
    ],
    image: IMG.equipe,
  },
  checklist: {
    title: 'Dicas do checklist',
    tips: [
      'Comece por um item pequeno. Terminar algo dá ânimo para o próximo.',
      'Marque só o que você realmente fez; é um guia para você.',
      'Pode pular o que não faz sentido agora e voltar depois.',
    ],
    image: IMG.conversa,
  },
  glossario: {
    title: 'Como estudar os termos',
    tips: [
      'Use o termo numa frase sua. Assim ele fica mais fácil de lembrar.',
      'Não precisa decorar tudo: procure quando aparecer numa vaga.',
    ],
    image: IMG.equipe,
  },
  perfil: {
    title: 'Sobre o seu perfil',
    tips: [
      'Suas respostas ajudam a sugerir os próximos passos. Atualize quando algo mudar.',
      'Refazer o questionário não apaga o que você já concluiu.',
    ],
    image: IMG.conquista,
  },
  assistente: {
    title: 'Conversando com o assistente',
    tips: [
      'Pergunte com detalhes: o curso, a área e o que você quer saber ajudam a resposta.',
      'Veja a resposta como sugestão e confira o que for importante.',
      'Não escreva documentos, senhas ou dados de outras pessoas.',
    ],
    image: IMG.conversa,
  },

  oportunidades: {
    title: 'Ao buscar vagas',
    tips: [
      'Busque por cargo e cidade, por exemplo "jovem aprendiz administrativo" em sua cidade.',
      'Salve as vagas que gostar e compare com calma antes de se candidatar.',
      'Nunca pague para trabalhar. Desconfie de quem pede dinheiro ou dados sensíveis.',
    ],
    image: IMG.escadaria,
  },

  comunicacao: {
    title: 'Mensagens com a sua voz',
    tips: [
      'Troque os trechos entre colchetes por informações verdadeiras.',
      'Mensagens curtas e educadas costumam ser lidas com mais atenção.',
      'Releia em voz alta antes de enviar.',
    ],
    image: IMG.escadaria,
  },
}

export function tipKeyFor(route: string): TipKey | null {
  const seg = route.split('/').filter(Boolean)
  switch (seg[0]) {
    case undefined:
    case 'entrar':
      return 'inicio'
    case 'jornada':
      return seg.length === 1 ? 'jornada' : null
    case 'curriculo':
      return 'curriculo'
    case 'desenvolvimento':
      return seg.length === 1 ? 'desenvolvimento' : seg.length === 2 ? 'aula' : null
    case 'checklist':
      return seg.length === 1 ? 'checklist' : null
    case 'glossario':
      return seg.length === 1 ? 'glossario' : null
    case 'assistente':
      return seg.length === 1 ? 'assistente' : null
    case 'comunicacao':
      return seg.length === 1 ? 'comunicacao' : null
    case 'oportunidades':
      return seg.length === 1 ? 'oportunidades' : null
    case 'perfil':
      return seg.length === 1 ? 'perfil' : null
    default:
      return null
  }
}
