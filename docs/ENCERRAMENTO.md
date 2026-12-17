# Encerramento da Upply

Roteiro para desligar a Upply de vez quando o periodo de uso acabar. Siga a ordem: exportar antes de apagar, apagar dados antes de revogar chaves, e so no fim conferir.

> Atencao: varios passos abaixo sao **irreversiveis**. Se houver qualquer chance de voltar a usar a Upply, faca um backup antes (passo 2).

> **Producao atual:** o site roda numa VPS HostGator (https://upply.app.br), com banco no Supabase. Os passos 3, 4, 5 e 7 abaixo foram escritos para o ambiente local; para a producao, siga a secao 7 de [OPERACAO.md](OPERACAO.md) (cancelar a VPS, apagar o projeto Supabase, revogar chaves, encerrar o login Google e o dominio).

## Checklist

### 1. Avisar os usuarios
- [ ] Publique um aviso (no site, redes ou e-mail) com a data de encerramento e a data limite para baixar os dados. Sugestao: pelo menos 15 dias de antecedencia.
- [ ] Explique que cada pessoa pode baixar seus dados pela rota `GET /api/account/export` (confirme se ja existe botao na tela de Perfil) e excluir a propria conta (`DELETE /api/account`).

### 2. Exportar o que voce quiser guardar
- [ ] Se quiser guardar uma copia do banco inteiro (contem dados pessoais: guarde com cuidado ou nao guarde):
  ```powershell
  docker compose --env-file .env -f infra/docker-compose.yml exec postgres pg_dump -U upply -d upply > upply-backup.sql
  ```
  (use o usuario e o banco definidos no seu `.env`). Guarde o arquivo em local protegido e apague-o quando nao precisar mais.
- [ ] O codigo-fonte e a documentacao nao contem dados pessoais e podem ser mantidos.

### 3. Parar os servicos
- [ ] Na raiz do projeto:
  ```powershell
  .\run-local.ps1 -Stop
  ```
  Isso encerra os 4 servicos Java e para (sem apagar) o Postgres. Feche tambem o `npm run dev`.

### 4. Apagar o banco e o volume (irreversivel)
- [ ] ```powershell
  docker compose --env-file .env -f infra/docker-compose.yml down -v
  ```
  O `-v` **apaga o volume `upply_pg`, com todos os usuarios, perfis, curriculos, vagas salvas e progresso. Nao ha como desfazer.** Sem backup do passo 2, os dados estao perdidos para sempre.
- [ ] Confira: `docker volume ls` nao deve listar `upply_pg`. Se listar: `docker volume rm upply_upply_pg` (o nome real aparece em `docker volume ls`).
- [ ] Opcional: `docker image rm postgres:16` para liberar espaco.

### 5. Apagar segredos locais
- [ ] Apague o `.env` e a pasta `.keys/` (chaves RSA do JWT). Com a chave privada apagada, nenhum token antigo pode ser emitido de novo.
- [ ] Apague `logs/` e `.run-pids`.
- [ ] Se algum dia copiou o `.env` para outro lugar (nuvem, pen drive, mensagens), apague tambem essas copias.

### 6. Revogar chaves e contas externas
- [ ] **Gemini (Google AI Studio)**: https://aistudio.google.com > *Get API key* > exclua a chave usada em `GEMINI_API_KEY`. Se o projeto do Google Cloud for apagado (abaixo), a chave some junto, mas exclua-a antes mesmo assim.
- [ ] **JSearch (RapidAPI)**: https://rapidapi.com > *My Apps* > exclua/regenere a chave do app; em *Subscriptions* cancele a assinatura do JSearch (mesmo o plano gratuito).
- [ ] **Login Google (OAuth)**: Google Cloud Console > *APIs e servicos > Credenciais* > exclua o ID do cliente OAuth (invalida o `GOOGLE_CLIENT_SECRET`). Em *Tela de consentimento*, remova usuarios de teste se for manter o projeto.
- [ ] **Projeto do Google Cloud**: *IAM e administrador > Configuracoes > Encerrar* (shut down). O projeto fica 30 dias em recuperacao antes de ser removido de vez.
- [ ] Opcional, para cada usuario do Google: em https://myaccount.google.com/permissions o acesso do app "Upply" pode ser removido; nao ha dado seu guardado la.

### 7. Se tiver ido para hospedagem
- [ ] **Banco (Supabase)**: no painel do projeto, *Settings > General > Delete project* (ou pause, se quiser manter por um tempo). Revogue tambem tokens de acesso e a *service role key*.
- [ ] **Front/servicos (Vercel, Render, Railway, Fly.io etc.)**: exclua o projeto/servico, as variaveis de ambiente e os dominios apontados.
- [ ] **Dominio e DNS**: remova registros ou deixe o dominio expirar; se o dominio for retomado por terceiros, nao deixe subdominios apontando para servicos apagados.
- [ ] **Repositorio**: confira que nenhum segredo foi commitado (`git log -p -S"API_KEY"`). Se algum vazou no historico, as chaves ja foram revogadas no passo 6; considere tornar o repositorio privado ou apaga-lo.
- [ ] Cancele qualquer cobranca ativa (cartao cadastrado nos provedores).

### 8. Token do RunComfy (geracao de imagens)
- [ ] Se ainda existir o volume Docker com o token do CLI do RunComfy:
  ```powershell
  docker volume rm runcomfy-config
  ```
  Se o comando disser que nao existe, nada a fazer. Revogue tambem o token no painel do RunComfy, se tiver sido criado la.

### 9. Conferir que nao restam dados pessoais
- [ ] `docker volume ls` sem `upply_pg` nem `runcomfy-config`; `docker ps -a` sem contêiner da Upply.
- [ ] Nenhum `.env`, `.keys/`, `upply-backup.sql`, `logs/` ou exportacoes de usuarios no computador, na lixeira, no OneDrive/nuvem ou em backups (verifique tambem o historico de versoes do OneDrive).
- [ ] Nenhum projeto ativo no Google Cloud, Supabase, RapidAPI ou hospedagem.
- [ ] Avise quem tiver pedido exclusao de dados (LGPD) que o pedido foi concluido.
- [ ] Opcional: apague a pasta `Upply` inteira se nao quiser manter o codigo.

## Resumo dos comandos destrutivos

| Comando | O que apaga | Desfazivel? |
|---|---|---|
| `run-local.ps1 -Stop` | Nada (so para) | Sim |
| `docker compose ... down -v` | Banco inteiro (volume `upply_pg`) | **Nao** |
| `docker volume rm runcomfy-config` | Token do RunComfy | Nao (gere outro token) |
| Excluir chaves e projeto nos provedores | Acesso as APIs | Parcial (projeto Google: 30 dias) |
