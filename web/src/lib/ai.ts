import { ApiError, request } from '../api'

/**
 * Cliente das funções de IA (Gemini), sempre via BFF: /api/ai/**.
 * A chave do Gemini fica só no servidor. Todas as chamadas exigem login.
 */

export interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}

export interface AiStatus {
  configured: boolean
  textModel?: string
  ttsModel?: string
}

export interface ResumeAnalysis {
  summary: string
  strengths: string[]
  improvements: string[]
  suggestions: string[]
}

export interface InterviewFeedback {
  strengths: string[]
  improvements: string[]
  /** Exemplo de resposta melhor, em primeira pessoa. */
  exampleAnswer: string
}

export type MessageKind = 'candidatura' | 'agradecimento' | 'follow-up' | 'apresentacao' | 'outro'

const post = <T>(path: string, body: unknown) =>
  request<T>(path, { method: 'POST', body: JSON.stringify(body) })

/** Traduz erros do servidor em mensagens claras para a pessoa. */
export function aiErrorMessage(e: unknown): string {
  if (e instanceof ApiError) {
    if (e.status === 503) return 'A IA não está disponível no momento. Tente novamente mais tarde.'
    if (e.status === 429) return 'Você atingiu o limite de uso da IA por agora. Tente de novo daqui a pouco.'
    if (e.status === 400 || e.status === 413) return 'O texto enviado é grande demais ou está inválido. Encurte e tente de novo.'
    if (e.status === 401) return 'Sua sessão expirou. Entre novamente.'
    return e.message
  }
  return 'Não foi possível falar com a IA. Verifique sua conexão.'
}

export const ai = {
  status: () => request<AiStatus>('/api/ai/status'),

  chat: (messages: ChatMessage[], profileSummary?: string) =>
    post<{ reply: string }>('/api/ai/chat', { messages, profileSummary }),

  /** `resume` é o objeto `content` do currículo; o servidor remove e-mail, telefone e links antes de enviar ao Gemini. */
  analyzeResume: (resume: unknown, jobDescription?: string) =>
    post<ResumeAnalysis>('/api/ai/resume/analyze', { resume, jobDescription }),

  interviewFeedback: (question: string, answer: string, interviewType?: string) =>
    post<InterviewFeedback>('/api/ai/interview/feedback', { question, answer, interviewType }),

  message: (kind: MessageKind, context: string, draft?: string) =>
    post<{ text: string }>('/api/ai/message', { kind, context, draft }),

  glossary: (term: string) =>
    post<{ explanation: string; example: string }>('/api/ai/glossary', { term }),

  /** Texto -> fala (WAV). Devolve uma URL de objeto para usar em <audio>; chame `URL.revokeObjectURL` ao terminar. */
  tts: async (text: string): Promise<string> => {
    let res: Response
    try {
      res = await fetch('/api/ai/tts', {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json', 'X-Upply-Client': 'web' },
        body: JSON.stringify({ text }),
      })
    } catch {
      throw new ApiError(0, 'Não foi possível conectar ao servidor.')
    }
    if (!res.ok) throw new ApiError(res.status, `Erro ${res.status}`)
    return URL.createObjectURL(await res.blob())
  },
}
