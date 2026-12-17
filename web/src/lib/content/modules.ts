/** Aulas de desenvolvimento profissional (conteúdo estático extraído do protótipo). */
export type LearningModule = {
  id: string;
  category: string;
  title: string;
  duration: string;
  description: string;
  objective: string;
  learn: string[];
  tips: string[];
  exampleTitle: string;
  example: string;
  practice: string;
  checklist?: string[];
  weeklyPlan?: Array<[string, string]>;
};

export const learningModules: LearningModule[] = [
  {
    id: "communication", category: "Comunicação", title: "Como se apresentar profissionalmente", duration: "5 min",
    description: "Fale sobre sua formação, habilidades e objetivos com clareza e confiança.",
    objective: "Aprender a falar sobre si mesmo de maneira clara, confiante e adequada ao ambiente profissional.",
    learn: ["A comunicação ajuda a transmitir confiança e profissionalismo quando você se apresenta, explica ideias e fala sobre experiências.", "Mesmo sem experiência profissional, você pode destacar sua formação, cursos, habilidades e interesses. Uma apresentação breve não precisa ser decorada."],
    tips: ["Comece dizendo seu nome e sua formação.", "Fale sobre conhecimentos e habilidades que realmente possui.", "Destaque seus interesses profissionais.", "Explique o que busca desenvolver e aprender.", "Evite respostas muito longas ou decoradas."],
    exampleTitle: "Exemplo de apresentação", example: "Olá, meu nome é Ana, sou estudante do Ensino Médio e estou em busca da minha primeira oportunidade profissional. Sou uma pessoa organizada, responsável e tenho interesse em desenvolver minhas habilidades e adquirir experiência no mercado de trabalho.",
    practice: "Escreva uma breve apresentação pessoal como se estivesse participando de uma entrevista de emprego. Inclua sua formação, algo que sabe fazer e o que gostaria de aprender.",
  },
  {
    id: "teamwork", category: "Trabalho em equipe", title: "Colaboração no dia a dia", duration: "5 min",
    description: "Colabore com respeito às diferentes ideias e responsabilidades.",
    objective: "Entender a importância da colaboração e do respeito às diferentes ideias dentro de uma equipe.",
    learn: ["Trabalhar em equipe é colaborar com outras pessoas para alcançar um objetivo em comum.", "No ambiente profissional, isso envolve compartilhar ideias, respeitar opiniões, cumprir responsabilidades e ajudar quando necessário.", "É possível desenvolver essa habilidade em trabalhos escolares, projetos em grupo e atividades voluntárias."],
    tips: ["Respeite as opiniões dos colegas.", "Cumpra as tarefas que ficaram sob sua responsabilidade.", "Compartilhe ideias e sugestões.", "Saiba ouvir e aceitar diferentes pontos de vista.", "Ofereça ajuda quando perceber que alguém precisa."],
    exampleTitle: "Situação prática", example: "Em um trabalho escolar, um integrante do grupo está com dificuldades para concluir sua parte. Em vez de ignorar a situação, você oferece ajuda e conversa com os demais para encontrar uma solução.",
    practice: "Pense em uma situação em que você precisou trabalhar em grupo. O que fez para contribuir com o resultado?",
  },
  {
    id: "emotional", category: "Inteligência emocional", title: "Como lidar com o nervosismo", duration: "5 min",
    description: "Reconheça suas emoções e encontre maneiras de agir mesmo com insegurança.",
    objective: "Reconhecer e administrar emoções em situações profissionais, especialmente durante processos seletivos.",
    learn: ["Sentir nervosismo antes de uma entrevista, apresentação ou novo desafio é completamente normal.", "Inteligência emocional envolve reconhecer o que você sente e encontrar maneiras de lidar com as emoções. O objetivo não é deixar de sentir medo ou insegurança, mas aprender a agir mesmo diante dessas situações."],
    tips: ["Prepare-se com antecedência para entrevistas e compromissos.", "Respire profundamente antes de responder.", "Organize seus pensamentos antes de falar.", "Não tenha medo de pedir alguns segundos para pensar.", "Entenda que cometer erros faz parte do aprendizado."],
    exampleTitle: "Situação prática", example: "Durante uma entrevista, o recrutador faz uma pergunta inesperada. Em vez de responder com pressa, você respira, organiza suas ideias e responde com tranquilidade.",
    practice: "Imagine que você está prestes a participar da sua primeira entrevista. Escreva três atitudes que podem ajudar você a se sentir mais preparado.",
  },
  {
    id: "proactivity", category: "Proatividade", title: "Iniciativa com responsabilidade", duration: "5 min",
    description: "Perceba como contribuir e resolver situações respeitando seus limites.",
    objective: "Identificar oportunidades de agir, contribuir e resolver situações sem precisar esperar por todas as orientações.",
    learn: ["Ser proativo é demonstrar iniciativa e disposição para contribuir. Uma pessoa proativa observa o que precisa ser feito, apresenta sugestões e busca soluções, respeitando responsabilidades e limites da função.", "Proatividade não significa fazer tudo sozinho nem tomar decisões sem autorização."],
    tips: ["Demonstre interesse em aprender novas atividades.", "Pergunte quando tiver dúvidas.", "Sugira melhorias quando identificar oportunidades.", "Cumpra suas responsabilidades sem precisar de cobranças constantes.", "Procure soluções antes de simplesmente apontar problemas."],
    exampleTitle: "Situação prática", example: "Você percebe que os materiais utilizados pela equipe estão desorganizados. Em vez de apenas esperar que alguém resolva, sugere uma forma de organizar os itens e pergunta ao responsável se pode ajudar.",
    practice: "Pense em uma situação escolar ou pessoal em que você poderia tomar a iniciativa para melhorar alguma atividade.",
  },
  {
    id: "posture", category: "Postura profissional", title: "Respeito e confiabilidade", duration: "5 min",
    description: "Construa uma imagem profissional positiva com atitudes do dia a dia.",
    objective: "Conhecer comportamentos que ajudam a construir uma imagem profissional positiva.",
    learn: ["Postura profissional é como você se comporta e se relaciona no trabalho. Ela envolve respeito, responsabilidade, ética e comprometimento.", "Não é necessário saber tudo para ser um bom profissional. Disposição para aprender, cumprir acordos e tratar as pessoas com respeito já são atitudes importantes."],
    tips: ["Seja pontual e respeite os horários.", "Trate todas as pessoas com educação.", "Cumpra os compromissos assumidos.", "Respeite as regras e orientações da empresa.", "Evite comentários ofensivos e fofocas.", "Mantenha uma atitude respeitosa, inclusive diante de dificuldades."],
    exampleTitle: "Situação prática", example: "Você percebe que não conseguirá entregar uma atividade no prazo combinado. Em vez de deixar para avisar depois, comunica o responsável com antecedência e explica a situação.",
    practice: "Identifique três atitudes que demonstram responsabilidade e confiança no ambiente profissional.",
  },
  {
    id: "organization", category: "Organização", title: "Planeje sua semana de busca", duration: "6 min",
    description: "Organize oportunidades, candidaturas, estudos e acompanhamento.",
    objective: "Organizar a rotina de preparação e procura por oportunidades profissionais.",
    learn: ["Buscar o primeiro emprego exige organização e constância. Enviar currículos sem acompanhar candidaturas ou deixar a preparação para a última hora pode dificultar o processo.", "Criar uma rotina ajuda a acompanhar oportunidades, cumprir prazos e identificar o que precisa ser melhorado."],
    tips: ["Separe um horário da semana para procurar oportunidades.", "Mantenha seu currículo atualizado.", "Anote as empresas para as quais enviou candidaturas.", "Acompanhe os retornos dos processos seletivos.", "Reserve momentos para estudar e desenvolver novas habilidades."],
    exampleTitle: "Exemplo de planejamento semanal", example: "Uma rotina possível distribui pesquisa, candidaturas, estudo, treino e acompanhamento ao longo da semana. Ajuste os dias e horários à sua realidade e aos seus estudos.",
    weeklyPlan: [["Segunda-feira", "Pesquisar novas oportunidades"], ["Terça-feira", "Enviar currículos"], ["Quarta-feira", "Estudar e desenvolver habilidades"], ["Quinta-feira", "Treinar para entrevistas"], ["Sexta-feira", "Acompanhar candidaturas e atualizar registros"]],
    practice: "Organize sua própria semana de busca por oportunidades. Anote em quais dias fará cada atividade e depois acompanhe o que conseguiu concluir.",
  },
  {
    id: "email", category: "Comunicação profissional", title: "E-mails e mensagens com clareza", duration: "5 min",
    description: "Escreva a recrutadores e empresas com clareza, educação e objetividade.",
    objective: "Comunicar-se adequadamente com recrutadores, empresas e profissionais por mensagens e e-mails.",
    learn: ["Saber escrever de maneira clara, educada e objetiva demonstra cuidado e interesse pela oportunidade.", "Antes de enviar, revise o texto, confira o destinatário e evite abreviações excessivas ou linguagem muito informal."],
    tips: ["Utilize uma saudação adequada.", "Apresente-se e explique o motivo do contato.", "Seja objetivo e educado.", "Revise a escrita antes de enviar.", "Finalize agradecendo pela atenção."],
    exampleTitle: "Mensagem para enviar um currículo", example: "Olá, tudo bem?\n\nMeu nome é Ana e gostaria de demonstrar meu interesse pela oportunidade de estágio divulgada pela empresa. Encaminho meu currículo para análise e fico à disposição para fornecer outras informações.\n\nAgradeço pela atenção!",
    practice: "Escreva uma mensagem profissional demonstrando interesse por uma vaga de emprego. Revise a saudação, sua apresentação, o motivo do contato e o agradecimento.",
  },
  {
    id: "firstday", category: "Primeiro dia", title: "Chegue preparado(a) ao primeiro dia", duration: "6 min",
    description: "Prepare-se para conhecer a equipe, a rotina e as atividades com tranquilidade.",
    objective: "Reduzir inseguranças e ajudar na adaptação à chegada ao primeiro emprego.",
    learn: ["O primeiro dia traz expectativas e dúvidas. É um momento de conhecer a equipe, entender as atividades e começar a se adaptar à rotina.", "Você não precisa chegar sabendo fazer tudo. O mais importante é demonstrar interesse, prestar atenção às orientações e ter disposição para aprender."],
    tips: ["Confirme horário e endereço com antecedência.", "Organize os documentos e materiais solicitados.", "Escolha roupa adequada ao ambiente.", "Procure chegar alguns minutos antes.", "Preste atenção às orientações recebidas.", "Não tenha vergonha de perguntar quando tiver dúvidas."],
    exampleTitle: "Checklist do primeiro dia", example: "Marque cada item quando estiver preparado para a chegada.",
    checklist: ["Conferir horário e endereço.", "Separar documentos solicitados.", "Organizar transporte e trajeto.", "Escolher a roupa adequada.", "Preparar-se para conhecer a equipe.", "Anotar orientações importantes."],
    practice: "Utilize o checklist para organizar tudo o que precisa antes do seu primeiro dia de trabalho.",
  },
  {
    id: "growth", category: "Desenvolvimento", title: "Transforme feedback em próximo passo", duration: "5 min",
    description: "Receba orientações, escolha uma ação e acompanhe sua evolução.",
    objective: "Receber orientações, reconhecer pontos de melhoria e usar essas informações para evoluir profissionalmente.",
    learn: ["Feedback é uma orientação sobre seu desempenho, comportamento ou atividade. Pode destacar pontos positivos e aspectos que precisam ser desenvolvidos.", "Receber uma crítica nem sempre é fácil, mas entender o que pode melhorar é uma oportunidade de crescimento. Nenhum profissional começa sabendo tudo: aprender faz parte da trajetória."],
    tips: ["Escute com atenção e evite interromper.", "Procure entender o que precisa ser melhorado.", "Não encare toda orientação como algo pessoal.", "Identifique atitudes que podem ser colocadas em prática.", "Acompanhe sua evolução ao longo do tempo."],
    exampleTitle: "Situação prática", example: "Seu supervisor informa que você precisa melhorar a organização das atividades. Em vez de desanimar, você começa a utilizar uma lista de tarefas e estabelece prioridades para cumprir os prazos.",
    practice: "Pense em uma habilidade que você gostaria de desenvolver e escreva uma ação prática que pode realizar para melhorá-la.",
  },
];

export const LESSON_STEPS = ['Aprenda', 'Veja na prática', 'Pratique', 'Conclua'] as const

export const getModule = (id: string) => learningModules.find((m) => m.id === id)
export const moduleCategories = Array.from(new Set(learningModules.map((m) => m.category)))
