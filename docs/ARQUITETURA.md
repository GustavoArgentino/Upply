# Arquitetura da Upply

Resumo tecnico da versao atual (execucao local).

## 1. Visao geral

```
React + Vite (:5173) --/api--> BFF (:8080) --JWT--> core (:8081) --> Postgres (:5433)
                                           |-JWT--> ai (:8082) --> Gemini
                                           '-JWT--> opportunities (:8083) --> JSearch (RapidAPI)
```

Stack: Java 21, Spring Boot 3, Maven, Flyway, Postgres 16 (Docker), React + Vite + TypeScript.

## 2. Responsabilidades

| Servico | Responsabilidade |
|---|---|
| **web** | Interface em pt-BR. Fala somente com `/api/**` (proxy do Vite para o BFF). Nao guarda token nem chave. |
| **bff** (8080) | Unico exposto ao navegador. Faz o OAuth do Google, emite o JWT (RS256) e o coloca em cookie httpOnly, exige o cabecalho CSRF, repassa chamadas aos outros servicos com o JWT do usuario, traduz erros (503 quando um servico interno cai), agrega `/api/health`. Limita tamanho de requisicao (128 KB para IA/vagas). |
| **core** (8081) | Unico dono do banco (Flyway, schema `core`). Usuario, perfil, curriculos, progresso, vagas salvas, exportacao/exclusao de conta. Toda consulta filtra pelo `sub` do JWT. |
| **ai** (8082) | Integra com o Gemini: chat, analise de curriculo, feedback de entrevista, mensagens, glossario e TTS. Prompts de sistema, limite de tamanho de entrada, sanitizacao do curriculo, limite por usuario. Sem chave -> 503 `ia_indisponivel`. |
| **opportunities** (8083) | Integra com o JSearch: busca, normalizacao, aceita so URLs https, cache, limite por usuario e teto mensal global. Sem chave -> 503 `indisponivel`. |

## 3. Contrato resumido de rotas

Todas passam pelo BFF (`/api/...`). Metodos POST/PUT/DELETE exigem `X-Upply-Client: web`. Rotas nao publicas exigem o cookie de sessao (sem ele: 401).

### BFF

| Metodo e rota | Descricao |
|---|---|
| `GET /api/health` | Estado de bff, core, ai, opportunities (publica) |
| `GET /api/auth/google/login` | Inicia OAuth (redireciona ao Google; 503 se nao configurado) (publica) |
| `GET /api/auth/google/callback` | Retorno do Google; valida `state` e PKCE, cria sessao (publica) |
| `POST /api/auth/dev-login` | Login sem senha, **so perfil `dev`** (publica) |
| `POST /api/auth/logout` | Limpa o cookie (204) |
| `GET /api/me` | Usuario logado |
| `GET/PUT /api/profile` | Perfil e respostas do questionario |
| `GET /api/account/export` | Exporta todos os dados do usuario |
| `DELETE /api/account` | Exclui a conta e os dados (204) e limpa o cookie |

### core (via BFF)

| Metodo e rota | Descricao e codigos |
|---|---|
| `GET /api/resumes` | Lista resumos de curriculos |
| `POST /api/resumes` | Cria (201); 400 se invalido (cor `#RRGGBB`, template `classico/moderno/minimalista`, content <= 64 KB); 409 no limite de 5 |
| `GET/PUT/DELETE /api/resumes/{id}` | Le, edita, exclui (204); 404 se nao existe **ou e de outro usuario** |
| `POST /api/progress` | Registra evento `{kind: module/checklist/interview/test, ref, done, payload<=4 KB}` (201) |
| `GET /api/progress` | Estado atual por item (ultimo evento de cada `kind+ref`) |
| `GET /api/progress/history?limit=` | Historico (1 a 200, padrao 50) |
| `GET /api/jobs/saved` | Vagas salvas |
| `POST /api/jobs/saved` | Salva: 201 se nova, 200 se ja existia (idempotente por `externalId`); 400 se URL nao for https publico; 409 no limite de 100 |
| `DELETE /api/jobs/saved/{id}` | Remove (204); 404 se de outro usuario |
| `POST /internal/users/upsert` | Interna: BFF cria/atualiza usuario; exige `X-Internal-Key` |

### ai (via BFF)

| Rota | Descricao |
|---|---|
| `GET /api/ai/status` | `{configured, textModel, ttsModel}` |
| `POST /api/ai/chat` | Assistente de carreira (ate 20 mensagens de 2000 caracteres) |
| `POST /api/ai/resume/analyze` | Analise de curriculo, com descricao de vaga opcional |
| `POST /api/ai/interview/feedback` | Feedback de resposta de entrevista |
| `POST /api/ai/message` | Redige mensagem (candidatura, agradecimento, follow-up, apresentacao, outro) |
| `POST /api/ai/glossary` | Explica um termo (ate 80 caracteres) |
| `POST /api/ai/tts` | Texto (ate 1200 caracteres) -> audio WAV |

### opportunities (via BFF)

| Rota | Descricao |
|---|---|
| `GET /api/opportunities/status` | `{configured, remaining, limit}` |
| `POST /api/opportunities/search` | `{query, location, type, modality, cursor}` -> `{results, nextCursor, cached}` |

## 4. Modelo de dados (schema `core`, migracoes Flyway V1 a V3)

- `app_user(id uuid, google_sub unique, email, name, picture_url, created_at)`. No dev-login o `google_sub` e `dev:<email>`.
- `profile(user_id pk/fk, age_range, education, course, interests[], experience, seeking[], selection, has_resume, resume_knowledge, interview_ready, difficulties[], skills[], learn_now[], goal, extra jsonb, onboarding_completed, updated_at)`.
- `resume(id, user_id, title, template, accent_color, content jsonb, updated_at)`.
- `saved_job(id, user_id, external_id, title, company, location, url, source, saved_at)`, unico `(user_id, external_id)`.
- `progress_event(id, user_id, kind, ref, payload jsonb, created_at)`. Tabela de eventos (append-only); o estado atual e o ultimo evento de cada `kind+ref`.
- Todas as tabelas filhas tem `on delete cascade` para `app_user`: apagar o usuario apaga tudo.

## 5. Fluxo de login Google

1. Front leva o usuario a `GET /api/auth/google/login`.
2. O BFF gera `state` e verificador PKCE, guarda em cookies curtos (10 min) e redireciona ao Google com escopos `openid email profile`.
3. Usuario autoriza; o Google redireciona para `GOOGLE_REDIRECT_URI` (`/api/auth/google/callback?code=...&state=...`).
4. O BFF compara `state` com o cookie (comparacao em tempo constante), troca o `code` por tokens no Google usando o `client_secret` (so no servidor) e le a identidade.
5. O BFF chama `core /internal/users/upsert` (com `X-Internal-Key`) com `googleSub`, e-mail e nome; o core cria ou atualiza o usuario e devolve o `id`.
6. O BFF emite o JWT, grava no cookie `upply_token` (httpOnly, SameSite=Lax) e redireciona ao front. Qualquer erro redireciona de volta sem criar sessao.

## 6. Fluxo de JWT

- Emissor unico: o BFF, com a chave privada RSA. Algoritmo **RS256**, emissor `upply-bff`, `sub` = id do usuario, claim `email`, validade 60 min.
- BFF, core, ai e opportunities validam com a chave publica (Spring resource server).
- O navegador envia o cookie ao BFF; o BFF o le (nunca nas rotas publicas `/api/auth/**`, para um token expirado nao impedir novo login) e repassa o mesmo JWT como `Authorization: Bearer` ao servico interno.
- Os servicos internos usam `sub` como identidade; nunca aceitam id de usuario vindo do corpo ou da URL.
- Logout limpa o cookie. Token expirado -> 401 e o usuario entra de novo.

## 7. Limites e cotas

| Limite | Valor | Escopo |
|---|---|---|
| Curriculos | 5 | por usuario |
| Vagas salvas | 100 | por usuario |
| Perfil `extra` / progresso `payload` / curriculo `content` | 8 KB / 4 KB / 64 KB | por requisicao |
| Corpo de requisicao a IA/vagas | 128 KB | por requisicao (BFF) |
| Gemini texto | 40/hora (`GEMINI_TEXT_PER_HOUR`) | por usuario |
| Gemini TTS | 30/hora (`GEMINI_TTS_PER_HOUR`) | por usuario |
| Buscas de vagas | 15/hora (`OPPORTUNITIES_PER_HOUR`) | por usuario |
| Buscas JSearch | 180/mes (`JSEARCH_MONTHLY_CAP`), plano gratuito = 200/mes | global, em memoria |
| Cache de buscas | 12 h, ate 200 entradas | global |
| Cota do Gemini no plano gratuito | definida pelo Google | global (chave) |

Limites por usuario e o contador mensal ficam em memoria: reiniciar o servico os zera.

## 8. Decisoes e riscos conhecidos

**Decisoes**
- Recomecar do zero (o prototipo da Manus e so referencia de design e conteudo).
- BFF emite o JWT; Supabase Auth nao e usado. Supabase, se vier, e so Postgres.
- Tres servicos + BFF (e nao um monolito nem muitos microservicos).
- `core` e o unico dono do banco, sem RLS; o isolamento e feito por codigo.
- Monorepo, Maven, Flyway, Postgres 16, portas 8080-8083, JWT RSA, cookie httpOnly.
- **Gemini no plano gratuito, por decisao do responsavel**, mesmo sabendo que o Google pode usar o conteudo e que ha restricoes para menores de 18. Registrado como risco aceito.
- Site temporario: o encerramento e documentado em `docs/ENCERRAMENTO.md`.

**Riscos**
- **Vazamento entre contas**: sem RLS, um filtro esquecido em uma consulta do core expoe dados de outro usuario. Mitigacao: testes de isolamento e o `e2e.ps1`.
- **Privacidade de menores com Gemini gratuito** (acima).
- **Cotas**: Gemini e JSearch gratuitos podem acabar; o usuario ve mensagem de indisponibilidade, nunca conteudo falso. Contadores em memoria podem ser zerados por reinicio.
- **`dev-login`**: se o perfil `dev` for ativado em ambiente publico, qualquer pessoa entra como qualquer e-mail. Nunca usar fora do local.
- **Memoria**: 4 JVMs (`-Xmx256m` cada) mais Postgres e front na mesma maquina.
- **IDs de modelo do Gemini mudam**: sobrescrever por `.env` quando necessario.
- **Tela de consentimento Google em modo teste**: so usuarios de teste cadastrados conseguem entrar; abrir ao publico exige publicar o app (e verificacao do Google).
- **Chaves e `.env` na maquina local**: protegem-se pelo acesso ao computador; apague-os no encerramento.
