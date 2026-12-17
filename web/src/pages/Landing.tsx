import { type ReactNode, useSyncExternalStore } from 'react'
import { getDeletedNotice, setDeletedNotice, subscribeDeletedNotice } from '../lib/account'
import { Link } from '../lib/router'
import { IconAssistant, IconBriefcase, IconChecklist, IconGlossary, IconLearn, IconMail, IconMic, IconResume, IconRoute } from '../components/art/Icons'
import '../landing.css'

export function Logo({ large = false }: { large?: boolean }) {
  return (
    <Link to="/" className={`lp-logo${large ? ' lg' : ''}`} aria-label="Upply, página inicial">
      <img src="/upply-logo-tight.png" alt="Upply" width={1313} height={389} decoding="async" />
    </Link>
  )
}

const Check = () => (
  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
    <path d="M20 6 9 17l-5-5" />
  </svg>
)

const STEPS = [
  ['Entre com Google', 'Um clique e pronto. Na primeira vez, sua conta é criada automaticamente.'],
  ['Responda o questionário', 'Perguntas rápidas sobre você, seus interesses e o momento que está vivendo.'],
  ['Receba sua jornada', 'Um caminho personalizado, com próximos passos claros para a sua busca.'],
  ['Use as ferramentas', 'Aulas, currículo, treino de entrevista, vagas e assistente para te acompanhar em cada etapa.'],
]

type Feature = { title: string; text: string; icon: ReactNode }

const GROUPS: { title: string; items: Feature[] }[] = [
  {
    title: 'Prepare-se',
    items: [
      { title: 'Minha Jornada', text: 'Um passo a passo montado a partir das suas respostas, para você saber por onde começar.', icon: <IconRoute /> },
      { title: 'Desenvolvimento profissional', text: '9 aulas curtas sobre comunicação, postura, organização e vida no trabalho.', icon: <IconLearn /> },
      { title: 'Checklist', text: 'Marque o que já fez e veja o que falta para estar pronto(a) para se candidatar.', icon: <IconChecklist /> },
      { title: 'Glossário', text: 'Termos do mundo do trabalho explicados em linguagem simples, com explicação extra por IA se você quiser.', icon: <IconGlossary /> },
    ],
  },
  {
    title: 'Mostre seu valor',
    items: [
      { title: 'Currículo', text: 'Monte o seu com modelos prontos, peça uma análise por IA e baixe em PDF quando quiser.', icon: <IconResume /> },
      { title: 'Simulador de entrevistas', text: 'Treine com perguntas por tipo ou personalizadas, responda por texto ou voz e receba feedback.', icon: <IconMic /> },
      { title: 'Comunicação profissional', text: 'Modelos de mensagem para editar e usar, com ajuda da IA para personalizar.', icon: <IconMail /> },
    ],
  },
  {
    title: 'Encontre oportunidades',
    items: [
      { title: 'Vagas', text: 'Busque vagas reais, salve as que interessam e aprenda a identificar golpes.', icon: <IconBriefcase /> },
      { title: 'Assistente de carreira', text: 'Converse com uma IA para tirar dúvidas sobre carreira e primeiros passos.', icon: <IconAssistant /> },
    ],
  },
]

const FAQ = [
  ['A Upply é gratuita?', 'Sim. Você usa as ferramentas disponíveis sem pagar nada.'],
  ['Preciso criar uma conta separada?', 'Não. Ao entrar com Google pela primeira vez, sua conta é criada automaticamente. Nas próximas vezes, você só entra.'],
  ['A Upply garante um emprego?', 'Não. A Upply orienta e prepara você. Ela não promete contratação nem seleciona candidatos para empresas.'],
  ['Que dados vocês coletam?', 'Guardamos o e-mail e o nome da sua conta Google, as respostas do questionário, os currículos que você cria, as vagas que você salva e o seu progresso. Não guardamos senha, gravações de voz nem data de nascimento.'],
  ['Como a inteligência artificial usa meu texto?', 'Os recursos de IA enviam o texto que você escreveu ao Google Gemini (plano gratuito, em que o Google pode usar o conteúdo para melhorar seus produtos). Antes do primeiro uso você vê um aviso. No currículo, removemos e-mail, telefone e links antes de enviar. Você pode usar o site inteiro sem usar a IA.'],
  ['De onde vêm as vagas?', 'De uma busca externa de vagas. Confira sempre a empresa no site oficial dela e nunca pague para trabalhar ou para participar de processo seletivo.'],
  ['Posso refazer o questionário?', 'Pode. Dá para refazer quando sua situação mudar e a jornada se ajusta.'],
  ['Posso excluir minha conta?', 'Pode. Você pode baixar ou excluir seus dados quando quiser, na página Perfil, depois de entrar.'],
]

export default function Landing() {
  const deleted = useSyncExternalStore(subscribeDeletedNotice, getDeletedNotice)
  return (
    <div className="lp">
      {deleted && (
        <p className="lp-notice" role="status">
          <span>Sua conta e seus dados foram excluídos.</span>
          <button type="button" onClick={() => setDeletedNotice(false)}>Fechar aviso</button>
        </p>
      )}
      <a className="lp-skip" href="#conteudo">Ir para o conteúdo</a>
      <header className="lp-top">
        <div className="lp-wrap">
          <Logo />
          <nav className="lp-nav" aria-label="Seções da página">
            <a href="#o-que-e">O que é</a>
            <a href="#como-funciona">Como funciona</a>
            <a href="#como-usar">Como usar</a>
            <a href="#perguntas">Perguntas</a>
          </nav>
          <div className="lp-actions">
            <Link to="/entrar" className="lp-btn ghost">Entrar</Link>
            <Link to="/entrar" className="lp-btn primary hide-sm">Criar conta</Link>
          </div>
        </div>
      </header>

      <main id="conteudo" tabIndex={-1}>
        <section className="lp-hero" aria-labelledby="hero-title">
          <div className="lp-wrap">
            <div>
              <span className="lp-eyebrow">Para quem está buscando o primeiro emprego</span>
              <h1 id="hero-title">Seu potencial merece uma <span>oportunidade</span></h1>
              <p className="lp-lead">A Upply ajuda você a se preparar para jovem aprendiz, estágio e primeiro emprego, com um caminho feito para o seu momento.</p>
              <div className="lp-cta">
                <Link to="/entrar" className="lp-btn primary big">Começar com Google</Link>
                <a href="#como-funciona" className="lp-btn ghost big">Ver como funciona</a>
              </div>
              <p className="lp-note">Entrar com Google cria sua conta automaticamente na primeira vez. Sem cadastro separado.</p>
            </div>
            <div className="lp-photo">
              <img
                src="/img/equipe-estudando.jpg"
                alt="Quatro jovens sorrindo enquanto estudam juntos em volta de um notebook, vestindo roupas roxas da Upply"
                width={1600}
                height={900}
                fetchPriority="high"
                decoding="async"
              />
            </div>
          </div>
        </section>

        <section className="lp-sec alt" id="o-que-e" aria-labelledby="o-que-e-title">
          <div className="lp-wrap lp-two">
            <div>
              <h2 id="o-que-e-title">O que é a Upply</h2>
              <p className="lp-intro">A Upply é uma plataforma de orientação para jovens que estão dando os primeiros passos no mercado de trabalho. Aqui você entende o caminho, prepara seu currículo e aprende o que ninguém explica.</p>
              <p className="lp-intro">Não prometemos contratação. Oferecemos preparo, clareza e confiança para você ir atrás da sua vaga.</p>
              <ul className="lp-tags" aria-label="Para quem é">
                <li>Jovem aprendiz</li>
                <li>Estágio</li>
                <li>Primeiro emprego</li>
              </ul>
            </div>
            <div className="lp-photo">
              <img
                src="/img/grupo-escadaria.jpg"
                alt="Cinco jovens sorrindo e conversando sentados em uma escadaria, diante de um painel roxo com a marca Upply"
                width={1600}
                height={900}
                loading="lazy"
                decoding="async"
              />
            </div>
          </div>
        </section>

        <section className="lp-sec" id="como-funciona" aria-labelledby="como-funciona-title">
          <div className="lp-wrap">
            <h2 id="como-funciona-title">Como funciona</h2>
            <p className="lp-intro">Quatro passos, no seu ritmo.</p>
            <ol className="lp-steps">
              {STEPS.map(([t, d], i) => (
                <li key={t}>
                  <span className="lp-num" aria-hidden="true">{i + 1}</span>
                  <h3><span className="sr-only">Passo {i + 1}: </span>{t}</h3>
                  <p>{d}</p>
                </li>
              ))}
            </ol>
          </div>
        </section>

        <section className="lp-sec lp-wavy" id="entrevistas" aria-labelledby="entrevista-title">
          <div className="lp-wrap lp-two flip">
            <div className="lp-photo">
              <img
                src="/img/entrevista.jpg"
                alt="Jovem sorrindo durante uma conversa de entrevista com uma recrutadora, que aparece de costas"
                width={1280}
                height={720}
                loading="lazy"
                decoding="async"
              />
            </div>
            <div>
              <h2 id="entrevista-title">Chegue com confiança à conversa</h2>
              <p className="lp-intro">No simulador de entrevistas e nas aulas de comunicação e postura você treina como se apresentar, responder com calma e contar a sua história. Entrevista também se aprende, com prática.</p>
              <ul className="lp-tags" aria-label="O que você treina">
                <li>Apresentação</li>
                <li>Postura</li>
                <li>Comunicação</li>
              </ul>
            </div>
          </div>
        </section>

        <section className="lp-sec alt" id="como-usar" aria-labelledby="como-usar-title">
          <div className="lp-wrap">
            <h2 id="como-usar-title">O que você encontra</h2>
            <p className="lp-intro">Ferramentas simples para usar no dia a dia da sua preparação, da primeira aula à candidatura.</p>
            {GROUPS.map((g) => (
              <div className="lp-group" key={g.title}>
                <h3 className="lp-group-title">{g.title}</h3>
                <ul className="lp-cards">
                  {g.items.map((f) => (
                    <li key={f.title}>
                      <div className="lp-ico">{f.icon}</div>
                      <h4>{f.title}</h4>
                      <p>{f.text}</p>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </div>
        </section>

        <section className="lp-sec" id="privacidade" aria-labelledby="priv-title">
          <div className="lp-wrap">
            <h2 id="priv-title">Seus dados, com cuidado</h2>
            <ul className="lp-priv">
              <li><Check /><span>Guardamos só o necessário: e-mail e nome da conta Google, respostas do questionário, currículos que você cria, vagas que salva e seu progresso.</span></li>
              <li><Check /><span>Não guardamos senha, gravações de voz nem data de nascimento.</span></li>
              <li><Check /><span>Os recursos de IA enviam o texto que você escreveu ao Google Gemini (plano gratuito: o Google pode usar o conteúdo para melhorar seus produtos). Você vê um aviso antes do primeiro uso, e no currículo removemos e-mail, telefone e links antes de enviar.</span></li>
              <li><Check /><span>Você pode usar o site sem usar a IA.</span></li>
              <li><Check /><span>Você pode baixar ou excluir seus dados quando quiser, na página Perfil, depois de entrar.</span></li>
            </ul>
          </div>
        </section>

        <section className="lp-sec alt" id="perguntas" aria-labelledby="faq-title">
          <div className="lp-wrap">
            <h2 id="faq-title">Perguntas frequentes</h2>
            <div className="lp-faq">
              {FAQ.map(([q, a]) => (
                <details key={q}>
                  <summary>{q}</summary>
                  <p>{a}</p>
                </details>
              ))}
            </div>
          </div>
        </section>

        <section className="lp-sec lp-final" aria-labelledby="final-title">
          <div className="lp-wrap">
            <div className="lp-final-photo">
              <img
                src="/img/primeira-conquista.jpg"
                alt="Jovem comemorando com o punho fechado ao olhar o celular, ao lado de um cartaz roxo sobre o primeiro emprego"
                width={1600}
                height={900}
                loading="lazy"
                decoding="async"
              />
            </div>
            <div className="lp-final-text">
              <h2 id="final-title">Pronto(a) para começar?</h2>
              <p>Leva poucos minutos. Entre com Google e monte sua jornada.</p>
              <div className="lp-cta">
                <Link to="/entrar" className="lp-btn primary big">Começar com Google</Link>
              </div>
            </div>
          </div>
        </section>
      </main>

      <footer className="lp-foot">
        <div className="lp-wrap">
          <Logo />
          <p>Upply. Orientação para o primeiro emprego. <Link to="/privacidade">Política de privacidade</Link></p>
        </div>
      </footer>
    </div>
  )
}
