import { type ReactNode, useCallback, useState } from 'react'

const KEY = 'upply.ai.consent.v1'

/** Leitura direta (sem hook): vale a qualquer momento, inclusive dentro de callbacks. */
export function hasAiConsent(): boolean {
  return read()
}

function read(): boolean {
  try {
    return localStorage.getItem(KEY) === '1'
  } catch {
    return false
  }
}

/** Ciência de que o texto vai para o Gemini. Guardada só neste navegador (localStorage). */
export function useAiConsent() {
  const [accepted, setAccepted] = useState(read)
  const accept = useCallback(() => {
    try {
      localStorage.setItem(KEY, '1')
    } catch {
      /* sem armazenamento: vale só nesta sessão */
    }
    setAccepted(true)
  }, [])
  return { accepted, accept }
}

/**
 * Envolve qualquer recurso de IA: enquanto a pessoa não confirmar o aviso, mostra o aviso no lugar do recurso.
 * Texto honesto sobre o plano gratuito do Gemini (o Google pode usar o conteúdo para melhorar seus produtos).
 */
export function AiConsentGate({ children }: { children: ReactNode }) {
  const { accepted, accept } = useAiConsent()
  if (accepted) return <>{children}</>
  return (
    <section className="card ai-consent" aria-labelledby="ai-consent-title">
      <h2 id="ai-consent-title">Antes de usar a IA</h2>
      <p>
        Os recursos de IA enviam o texto que você escrever para o <strong>Google Gemini</strong>, no plano gratuito.
        Nesse plano o Google pode usar o conteúdo para melhorar os produtos dele, e pessoas podem revisá-lo.
      </p>
      <ul>
        <li>Não escreva dados sensíveis: documentos, endereço, senhas ou informações de terceiros.</li>
        <li>No currículo, a Upply remove e-mail, telefone, links, cidade e sobrenome antes de enviar. Todo o resto que você digitar vai junto, como escolas, empresas e textos livres.</li>
        <li>No chat, na entrevista e nas mensagens, o que você escrever é enviado como está.</li>
        <li>As respostas da IA são sugestões. Revise antes de usar e não dependem de aprovação em vaga.</li>
        <li>Ao falar em voz alta, o áudio da resposta é gerado pelo Gemini; para ditar a sua voz, o navegador pode enviar o áudio para o serviço dele.</li>
      </ul>
      <button type="button" className="btn" onClick={accept}>Entendi e quero usar a IA</button>
    </section>
  )
}
