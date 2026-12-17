# Upply

A Upply ajuda jovens a se preparar para o primeiro emprego (jovem aprendiz, estagio, primeiro emprego): questionario de perfil, curriculo, simulador de entrevista, vagas, aulas de soft skills, assistente de carreira, checklist e glossario. Tudo em portugues do Brasil, com login Google e IA (Gemini) sempre chamada pelo servidor.

**Site no ar: https://upply.app.br**

O site e **temporario** e de baixo trafego. Para desligar tudo de vez, veja [docs/ENCERRAMENTO.md](docs/ENCERRAMENTO.md). Detalhes tecnicos em [docs/ARQUITETURA.md](docs/ARQUITETURA.md).

## Arquitetura

```
Navegador
   |  somente /api/** (cookie httpOnly)
   v
React + Vite (:5173)  --proxy /api-->  BFF (:8080)
                                         |  Authorization: Bearer <JWT>
                                         +--> core          (:8081) --> Postgres (:5433, schema core)
                                         +--> ai            (:8082) --> Gemini API   (externo)
                                         +--> opportunities (:8083) --> JSearch API  (externo, via RapidAPI)
```

Somente o BFF fala com o navegador. Os servicos internos escutam em `127.0.0.1` e exigem JWT.

## Pre-requisitos

- JDK 21
- Maven 3.9
- Node.js (usado: 24) e npm
- Docker Desktop (Postgres 16 em contêiner)
- PowerShell (Windows)

> O `run-local.ps1` procura o JDK em `C:\Program Files\Microsoft\jdk-21*` e o Maven em `C:\Tools\apache-maven-3.9.16\bin`. Se instalou em outro lugar, ajuste essas duas linhas do script.

## Como rodar localmente

1. Copie `.env.example` para `.env` e preencha (veja a tabela abaixo).
2. Gere o par de chaves RSA do JWT em `.keys/` (`jwt-private.pem` e `jwt-public.pem`; os caminhos vem de `JWT_PRIVATE_KEY_PATH` / `JWT_PUBLIC_KEY_PATH`). A pasta `.keys/` e ignorada pelo Git.
3. Na raiz, suba Postgres e os 4 servicos:
   ```powershell
   .\run-local.ps1            # sobe tudo (compila na primeira vez)
   .\run-local.ps1 -Build     # forca recompilar os servicos
   .\run-local.ps1 -Stop      # para os servicos Java e o Postgres
   ```
4. Em outro terminal, o front:
   ```powershell
   cd web
   npm install
   npm run dev
   ```
5. Abra http://localhost:5173.

| Componente | Porta |
|---|---|
| Front (Vite) | 5173 |
| BFF | 8080 |
| core | 8081 |
| ai | 8082 |
| opportunities | 8083 |
| Postgres (Docker) | 5433 (mapeada para 5432 do contêiner) |

Logs dos servicos ficam em `logs/`. Saude de tudo: http://localhost:5173/api/health.

## Variaveis do `.env`

Nunca versione o `.env` (ele esta no `.gitignore`). O `.env.example` traz so valores de exemplo.

| Nome | Para que serve | Onde obter | Obrigatoria? |
|---|---|---|---|
| `POSTGRES_DB` | Nome do banco criado no contêiner | Voce escolhe (`upply`) | Sim |
| `POSTGRES_USER` | Usuario do Postgres | Voce escolhe | Sim |
| `POSTGRES_PASSWORD` | Senha do Postgres | Gere uma senha forte | Sim |
| `DB_URL` | URL JDBC usada pelo core | `jdbc:postgresql://localhost:5433/upply` | Sim |
| `DB_USER` | Usuario do core no banco | Igual a `POSTGRES_USER` | Sim |
| `DB_PASSWORD` | Senha do core no banco | Igual a `POSTGRES_PASSWORD` | Sim |
| `INTERNAL_API_KEY` | Chave compartilhada BFF -> core nas rotas `/internal/**` | Gere um valor aleatorio longo | Sim |
| `JWT_PRIVATE_KEY_PATH` | Chave privada RSA (so o BFF le; assina o JWT) | Voce gera (`.keys/jwt-private.pem`) | Sim |
| `JWT_PUBLIC_KEY_PATH` | Chave publica RSA (todos os servicos validam o JWT) | Voce gera (`.keys/jwt-public.pem`) | Sim |
| `SPRING_PROFILES_ACTIVE` | Perfil Spring. `dev` habilita o `dev-login` | `dev` so local; **nunca em producao** | Sim |
| `GOOGLE_CLIENT_ID` | ID do cliente OAuth do Google | Google Cloud Console (abaixo) | Para login Google |
| `GOOGLE_CLIENT_SECRET` | Segredo do cliente OAuth | Google Cloud Console | Para login Google |
| `GOOGLE_REDIRECT_URI` | URL de retorno do OAuth | `http://localhost:5173/api/auth/google/callback` | Para login Google |
| `GEMINI_API_KEY` | Chave da API Gemini | Google AI Studio | Para recursos de IA |
| `GEMINI_TEXT_MODEL` | Modelo de texto (opcional) | Lista de modelos do AI Studio | Nao (tem padrao) |
| `GEMINI_TTS_MODEL` | Modelo de voz/TTS (opcional) | Lista de modelos do AI Studio | Nao (tem padrao) |
| `GEMINI_TTS_VOICE` | Voz do TTS (opcional, padrao `Kore`) | Documentacao do Gemini | Nao |
| `GEMINI_TEXT_PER_HOUR` / `GEMINI_TTS_PER_HOUR` | Limite por usuario por hora (padroes 40 e 30) | Voce escolhe | Nao |
| `JSEARCH_API_KEY` | Chave do JSearch (RapidAPI) | RapidAPI | Para buscar vagas |
| `JSEARCH_MONTHLY_CAP` | Teto interno de buscas por mes (padrao 180) | Voce escolhe | Nao |
| `OPPORTUNITIES_PER_HOUR` | Limite de buscas por usuario por hora (padrao 15) | Voce escolhe | Nao |

Sem as chaves de Gemini/JSearch, os servicos respondem 503 com mensagem de indisponibilidade; a Upply **nunca** inventa respostas de IA nem vagas.

## Configurar o login Google

1. Em https://console.cloud.google.com crie um projeto (ex.: `upply`).
2. **APIs e servicos > Tela de consentimento OAuth**: tipo *Externo*, deixe em modo **Teste** e adicione os e-mails que vao testar como *usuarios de teste*.
3. **Credenciais > Criar credenciais > ID do cliente OAuth > Aplicativo da Web**.
4. Em *Origens JavaScript autorizadas* coloque `http://localhost:5173`.
5. Em *URIs de redirecionamento autorizados* coloque `http://localhost:5173/api/auth/google/callback`.
6. Copie o ID e o segredo para `GOOGLE_CLIENT_ID` e `GOOGLE_CLIENT_SECRET` no `.env` e reinicie (`run-local.ps1 -Stop` e depois `run-local.ps1`).

## Configurar o Gemini

1. Entre em https://aistudio.google.com, crie uma chave de API e coloque em `GEMINI_API_KEY`.
2. Os modelos sao configuraveis: `GEMINI_TEXT_MODEL`, `GEMINI_TTS_MODEL` e `GEMINI_TTS_VOICE`. Os IDs de modelo mudam com o tempo; se uma chamada falhar com "modelo nao encontrado", confira a lista atual no AI Studio e sobrescreva pelo `.env`.

**Decisao e risco conhecido (plano gratuito do Gemini).** No plano gratuito, o Google **pode usar o conteudo enviado** para melhorar seus produtos, e ha **restricoes de uso para menores de 18 anos**, que sao parte do publico da Upply. O responsavel pelo projeto decidiu seguir assim mesmo. Mitigacoes adotadas: o front nunca fala com o Gemini (so o servico `ai`), a entrada e limitada em tamanho, sao coletados poucos dados pessoais e nao ha documentos nem data de nascimento. O risco continua existindo e deve ser revisto antes de abrir o site a mais pessoas (um plano pago muda os termos de uso de dados).

## Configurar o JSearch (vagas)

1. Crie conta em https://rapidapi.com e assine a API **JSearch** no plano gratuito (**200 buscas por mes**).
2. Coloque a chave em `JSEARCH_API_KEY`.
3. O servico aplica cache de 12 h, limite por usuario por hora e um teto interno mensal `JSEARCH_MONTHLY_CAP` (padrao 180, abaixo dos 200 do plano, para sobrar margem). O contador fica em memoria e zera se o servico reiniciar; por isso o teto e conservador.

## Testes

```powershell
mvn -f services/pom.xml test        # testes dos 4 servicos (precisa de Docker se usarem Postgres)
cd web; npm run build               # type-check (tsc) + build do front
.\scripts\e2e.ps1                   # fumaca ponta a ponta (servicos e front ja rodando)
```

O `e2e.ps1` cria dois usuarios descartaveis (`e2e-a-<timestamp>@teste.local` e `e2e-b-...`) via `dev-login`, testa as rotas e apaga as contas no final. Por padrao **nao gasta cota**; opcoes:

- `-BaseUrl http://localhost:5173` (padrao)
- `-ComIA` faz UMA chamada de glossario ao Gemini
- `-ComVagas` faz UMA busca no JSearch (gasta 1 das 200 do mes)

Sai com codigo diferente de zero se algo falhar.

## Estrutura de pastas

```
Upply/
  services/            pom.xml pai + bff/ core/ ai/ opportunities/ (Spring Boot, Java 21)
  web/                 React + Vite + TypeScript
  infra/               docker-compose.yml (Postgres 16, volume upply_pg)
  scripts/             e2e.ps1
  docs/                ARQUITETURA.md, OPERACAO.md, ENCERRAMENTO.md
  reference/           prototipo original (somente leitura)
  .env.example         modelo das variaveis (sem segredos)
  run-local.ps1        sobe/para tudo localmente
```

Ignorados pelo Git: `.env`, `.keys/`, `logs/`, `.run-pids`, `target/`, `node_modules/`.

## Seguranca

- **JWT RS256** em cookie `httpOnly` (`upply_token`, `SameSite=Lax`, `Secure` fora do ambiente local). O JavaScript do navegador nunca le o token. Expira em 60 min.
- **CSRF**: metodos que alteram estado (POST/PUT/DELETE) exigem o cabecalho `X-Upply-Client`; sem ele o BFF responde 403.
- **Servicos internos** (core, ai, opportunities) escutam so em `127.0.0.1` e rejeitam requisicoes sem JWT valido; `/internal/**` do core exige ainda `INTERNAL_API_KEY`.
- **Isolamento por usuario**: toda consulta do core filtra pelo `sub` do JWT; ha testes de isolamento (usuario B recebe 404 em dados do usuario A).
- **`dev-login` so existe com o perfil `dev`** (`SPRING_PROFILES_ACTIVE=dev`). Ele cria sessao para qualquer e-mail sem senha. **NUNCA ative em producao.**
- Segredos so em variaveis de ambiente / `.env`; nunca no codigo nem no navegador.
- Privacidade: nao se coleta data de nascimento nem documentos (so faixa etaria); a conta e os dados podem ser exportados e excluidos (`GET /api/account/export`, `DELETE /api/account`).
