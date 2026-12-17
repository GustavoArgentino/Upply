export interface InterviewType {
  id: string
  title: string
  intro: string
  questions: string[]
}

export const CUSTOM_ID = 'personalizada'

export const INTERVIEW_TYPES: InterviewType[] = [
  {
    id: 'jovem-aprendiz',
    title: 'Jovem aprendiz',
    intro: 'Para quem busca o primeiro contato com o mundo do trabalho por meio de um programa de aprendizagem.',
    questions: [
      'Conte um pouco sobre você.',
      'Por que você quer ser jovem aprendiz?',
      'Como você pretende conciliar a escola e o trabalho?',
      'O que você espera aprender nesta oportunidade?',
      'Fale de uma situação em que você ajudou alguém ou trabalhou em grupo.',
      'Como você reage quando não entende uma tarefa?',
      'Onde você gostaria de estar daqui a alguns anos?',
    ],
  },
  {
    id: 'estagio',
    title: 'Estágio',
    intro: 'Para quem está cursando ensino técnico ou superior e busca experiência na área de estudo.',
    questions: [
      'Fale um pouco sobre você e sobre o seu curso.',
      'Por que você escolheu essa área de estudo?',
      'Por que quer estagiar nesta empresa?',
      'Qual projeto ou trabalho da escola ou da faculdade mais te deixou orgulhoso(a)?',
      'Como você organiza seu tempo entre estudos e estágio?',
      'Conte como você lida com críticas e correções.',
      'O que você espera aprender com este estágio?',
      'Quais são seus pontos fortes e o que você ainda quer desenvolver?',
    ],
  },
  {
    id: 'primeiro-emprego',
    title: 'Primeiro emprego',
    intro: 'Para quem ainda não tem experiência registrada e quer mostrar o que já sabe fazer.',
    questions: [
      'Conte um pouco sobre você.',
      'Por que você se interessou por esta vaga?',
      'Mesmo sem experiência em empresa, o que você já fez que mostra responsabilidade?',
      'Quais são suas qualidades e o que você quer melhorar?',
      'Como você lida com uma tarefa nova que nunca fez?',
      'Como você trata pessoas que pensam diferente de você?',
      'Qual é a sua disponibilidade de horário?',
    ],
  },
  {
    id: 'comportamental',
    title: 'Comportamental / RH',
    intro: 'Perguntas sobre atitudes e situações do dia a dia, comuns na conversa com o RH.',
    questions: [
      'Fale sobre uma situação difícil que você enfrentou e como lidou com ela.',
      'Conte uma vez em que você errou e o que aprendeu.',
      'Como você reage sob pressão ou com prazos curtos?',
      'Descreva uma situação em que precisou trabalhar com alguém com quem tinha pouca afinidade.',
      'Dê um exemplo de quando você tomou a iniciativa.',
      'Como você costuma lidar com mudanças inesperadas?',
      'O que te motiva no trabalho?',
      'Você tem alguma pergunta para nós?',
    ],
  },
]

export const findType = (id: string) => INTERVIEW_TYPES.find((t) => t.id === id)
