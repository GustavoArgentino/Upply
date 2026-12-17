import type { MessageKind } from '../ai'

export interface MessageTemplate {
  id: string
  title: string
  kind: MessageKind
  text: string
}

/** Modelos de mensagem editáveis. Os trechos entre colchetes devem ser trocados por informações verdadeiras. */
export const messageTemplates: MessageTemplate[] = [
  { id: 'email', title: 'Enviar currículo por e-mail', kind: 'candidatura', text: 'Olá, [nome].\n\nTenho interesse na oportunidade de [vaga]. Estou enviando meu currículo para sua consideração.\n\nAgradeço pela atenção e fico à disposição para conversar.\n\nAtenciosamente,\n[seu nome]' },
  { id: 'linkedin', title: 'Contatar recrutador pelo LinkedIn ou WhatsApp', kind: 'apresentacao', text: 'Olá, [nome]. Vi a oportunidade de [vaga] e gostaria de saber um pouco mais sobre o processo. Tenho interesse na área de [área] e estou me preparando para contribuir e aprender. Obrigado(a) pela atenção!' },
  { id: 'invite', title: 'Responder a convite para entrevista', kind: 'outro', text: 'Olá, [nome]. Agradeço pelo convite para conversar sobre a oportunidade de [vaga]. Confirmo minha disponibilidade para [data/horário]. Caso haja alguma orientação para a conversa, fico à disposição. Até breve!' },
  { id: 'followup', title: 'Perguntar sobre andamento de seleção', kind: 'follow-up', text: 'Olá, [nome]. Participei da conversa para a oportunidade de [vaga] em [data] e gostaria de saber se há alguma atualização sobre as próximas etapas. Continuo à disposição. Agradeço pela atenção.' },
  { id: 'thanks', title: 'Agradecer após entrevista', kind: 'agradecimento', text: 'Olá, [nome]. Obrigado(a) pela conversa sobre a oportunidade de [vaga]. Foi bom conhecer mais sobre [aspecto real da conversa]. Sigo à disposição e agradeço pela consideração.' },
  { id: 'absence', title: 'Justificar ausência em entrevista', kind: 'outro', text: 'Olá, [nome]. Peço desculpas, mas surgiu um imprevisto e não conseguirei participar da conversa prevista para [data/horário]. Se for possível, gostaria de verificar outro horário. Agradeço pela compreensão.' },
]
