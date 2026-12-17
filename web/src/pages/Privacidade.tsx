import { Link } from '../lib/router'
import { Logo } from './Landing'
import '../landing.css'

const CONTATO = 'gustavo.argentino9@gmail.com'

/** Página pública (vale logado ou não). Texto escrito a partir do que o código realmente faz. */
export default function Privacidade() {
  return (
    <div className="lp">
      <a className="lp-skip" href="#conteudo">Ir para o conteúdo</a>
      <header className="lp-top">
        <div className="lp-wrap"><Logo /></div>
      </header>
      <main id="conteudo" className="lp-legal" tabIndex={-1}>
        <article className="lp-legal-card" aria-labelledby="priv-titulo">
          <h1 id="priv-titulo">Política de privacidade</h1>
          <p className="lp-legal-date">Atualizada em 8 de novembro de 2026</p>
          <p>
            A Upply ajuda jovens a se preparar para o primeiro emprego. Aqui explicamos, de forma simples, quais dados
            usamos, para quê, com quem eles passam e como você controla tudo isso.
          </p>

          <h2>1. Quem é o responsável</h2>
          <p>
            A Upply é um projeto pessoal e <strong>temporário</strong>, de baixo tráfego. O responsável pelos dados é o
            mantenedor do projeto. Para qualquer pedido ou dúvida sobre privacidade, escreva para{' '}
            <a href={`mailto:${CONTATO}`}>{CONTATO}</a>.
          </p>

          <h2>2. Quais dados guardamos</h2>
          <ul>
            <li><strong>Da sua conta Google:</strong> e-mail e nome. Não guardamos a sua foto nem a sua senha do Google.</li>
            <li><strong>Do questionário:</strong> faixa etária, escolaridade, curso, interesses, experiência, dificuldades e objetivos que você informar.</li>
            <li><strong>Currículos</strong> que você criar na Upply (até 5).</li>
            <li><strong>Vagas</strong> que você salvar (até 100).</li>
            <li><strong>Progresso</strong> nas lições, listas e simulações.</li>
          </ul>
          <p>
            <strong>Não pedimos</strong> data de nascimento, documentos (CPF, RG), endereço completo nem gravamos a sua voz.
          </p>

          <h2>3. Para que usamos</h2>
          <p>
            Só para fazer a Upply funcionar para você: entrar na sua conta, sugerir um caminho de preparação, guardar o que
            você produziu e mostrar o seu progresso. Não vendemos dados, não fazemos publicidade e não usamos ferramentas de
            análise ou rastreamento.
          </p>

          <h2>4. Com quem os dados passam</h2>
          <p>Para funcionar, a Upply usa serviços de terceiros. Eles só recebem o necessário:</p>
          <ul>
            <li><strong>Google (login):</strong> confirma quem é você quando você escolhe &quot;Entrar com Google&quot;.</li>
            <li><strong>Supabase:</strong> guarda o banco de dados (servidores nos Estados Unidos).</li>
            <li><strong>HostGator:</strong> hospeda o site e os servidores da Upply, no Brasil.</li>
            <li><strong>Google Gemini (IA):</strong> recebe o texto que você escrever nos recursos de IA (veja a seção 5).</li>
            <li><strong>JSearch (via RapidAPI):</strong> recebe o termo de busca e a localidade que você digitar para procurar vagas. Não enviamos o seu nome nem o seu e-mail.</li>
            <li><strong>Google Fonts:</strong> a fonte das páginas é carregada de servidores do Google, que podem registrar o endereço IP da requisição.</li>
          </ul>

          <h2>5. Inteligência artificial</h2>
          <p>
            Os recursos de IA (assistente, análise de currículo, feedback de entrevista, mensagens, glossário e voz) são{' '}
            <strong>opcionais</strong> e só funcionam depois que você confirma um aviso. Quando você os usa, o texto que
            escreveu é enviado ao <strong>Google Gemini, no plano gratuito</strong>. Nesse plano, o Google pode usar o
            conteúdo para melhorar os produtos dele, e pessoas podem revisá-lo.
          </p>
          <ul>
            <li>Não escreva dados sensíveis, documentos, endereço, senhas ou informações de outras pessoas.</li>
            <li>No currículo, removemos e-mail, telefone, links, cidade e sobrenome antes de enviar. O restante vai junto.</li>
            <li>Se você ditar a resposta em voz alta, o navegador pode enviar o áudio ao serviço de reconhecimento de voz dele. A Upply não guarda o áudio.</li>
            <li>As respostas da IA são sugestões. Revise antes de usar.</li>
          </ul>

          <h2>6. Menores de 18 anos</h2>
          <p>
            Muitas pessoas que usam a Upply têm menos de 18 anos. Se for o seu caso, converse com um responsável antes de
            criar a conta e, principalmente, antes de usar os recursos de IA. Os termos do plano gratuito do Gemini têm
            restrições para menores, por isso a IA é opcional e avisada antes do uso.
          </p>

          <h2>7. Cookies e armazenamento no navegador</h2>
          <ul>
            <li>
              Um <strong>cookie de sessão</strong> (<code>upply_token</code>) mantém você logado por até 60 minutos. Ele é
              protegido (httpOnly e seguro) e o JavaScript da página não consegue lê-lo.
            </li>
            <li>Cookies curtos (10 minutos) usados só durante o login com o Google, para evitar fraudes.</li>
            <li>No armazenamento do navegador, guardamos apenas o aviso de que você já leu o texto da IA.</li>
            <li>Não usamos cookies de publicidade nem de análise.</li>
          </ul>

          <h2>8. Seus direitos e como exercê-los</h2>
          <p>
            Pela LGPD (Lei 13.709/2018), você pode acessar, corrigir, levar e apagar os seus dados. Dentro da Upply, em{' '}
            <Link to="/perfil">Perfil</Link> &rarr; &quot;Seus dados e privacidade&quot;, você pode:
          </p>
          <ul>
            <li><strong>Baixar uma cópia</strong> de tudo o que guardamos sobre você (arquivo JSON).</li>
            <li><strong>Excluir a sua conta</strong>, o que apaga tudo de forma permanente.</li>
          </ul>
          <p>
            Se preferir, escreva para <a href={`mailto:${CONTATO}`}>{CONTATO}</a>. Você também pode revogar o acesso da Upply
            à sua conta Google a qualquer momento, nas configurações de segurança do Google.
          </p>

          <h2>9. Por quanto tempo guardamos</h2>
          <p>
            Até você excluir a conta. Como o serviço é temporário, quando ele for encerrado todos os dados serão apagados
            dos servidores e do banco de dados.
          </p>

          <h2>10. Segurança</h2>
          <p>
            A conexão é criptografada (HTTPS), cada conta só enxerga os próprios dados e os segredos do servidor não ficam
            no navegador. Nenhum sistema é 100% seguro, mas tomamos cuidados razoáveis para um projeto deste porte.
          </p>

          <h2>11. Mudanças nesta política</h2>
          <p>Se algo mudar de forma relevante, atualizamos esta página e a data no topo.</p>

          <Link to="/" className="lp-back">Voltar para o início</Link>
        </article>
      </main>
      <footer className="lp-foot">
        <div className="lp-wrap">
          <Logo />
          <p>Upply. Orientação para o primeiro emprego.</p>
        </div>
      </footer>
    </div>
  )
}
