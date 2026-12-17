# Operacao da Upply em producao

Guia pratico para quem mantem o site no ar: como o servidor esta montado, como atualizar o codigo, como resolver problemas comuns e como parar ou encerrar tudo.

Ultima atualizacao: 8 de novembro de 2026.

## 1. Mapa do que existe

```
Navegador -> https://upply.app.br
               |
             Caddy (HTTPS automatico, porta 443)   <- VPS HostGator, Sao Paulo
               |-- /      arquivos do front   (/opt/upply/web)
               '-- /api   BFF 127.0.0.1:8080
                            |-- core           127.0.0.1:8081 --> Supabase (Postgres, EUA)
                            |-- ai             127.0.0.1:8082 --> Google Gemini
                            '-- opportunities  127.0.0.1:8083 --> JSearch (RapidAPI)
```

| Item | Valor |
|---|---|
| Site | https://upply.app.br (o `www` redireciona para ele) |
| Politica de privacidade | https://upply.app.br/privacidade |
| Servidor (VPS) | HostGator "VPS OCI NVMe 2": 1 vCPU, 2 GB RAM, 50 GB, Ubuntu 22.04 |
| IP | 143.95.189.70 |
| SSH | usuario `upply`, **porta 22022**, so por chave (sem senha, sem root) |
| Chave SSH (no seu PC) | `C:\Users\Riva\.ssh\upply_vps` (privada: nunca envie a ninguem) |
| Jars dos servicos | `/opt/upply/upply-<servico>-0.1.0.jar` |
| Front publicado | `/opt/upply/web` |
| Segredos e variaveis | `/etc/upply/upply.env` e chaves JWT em `/etc/upply/keys/` (so o servidor) |
| Servicos systemd | `upply-core`, `upply-ai`, `upply-opportunities`, `upply-bff` e `caddy` |
| Configuracao do Caddy | `/etc/caddy/Caddyfile` |
| Dominio | `upply.app.br`, no Registro.br (expira em 08/11/2027) |
| Login Google | projeto `upply-514101` no Google Cloud, app **em producao** (qualquer conta Google entra) |
| Banco | Supabase (conexao Session pooler, schema `core`) |

Firewall (ufw): so as portas 22022, 80 e 443 ficam abertas. O fail2ban bloqueia IPs que erram o SSH.

## 2. Entrar no servidor

No PowerShell do Windows:

```powershell
ssh -i "$env:USERPROFILE\.ssh\upply_vps" -p 22022 upply@143.95.189.70
```

- Pede a frase-senha da chave (a que voce definiu). Prompt `upply@vpsbr-16430264:~$` = entrou.
- `exit` sai.
- **Se perder o acesso por SSH**: no painel da HostGator, na pagina da VPS, o botao **Abrir console** abre um terminal sem SSH (precisa de login com senha de um usuario do servidor; o root nao entra por SSH, mas entra no console).
- Nunca use `ssh root@...`: o root esta bloqueado de proposito.

## 3. Ver se esta tudo bem

Na VPS:

```bash
systemctl is-active upply-core upply-ai upply-opportunities upply-bff caddy
curl -s http://127.0.0.1:8080/api/health; echo     # {"bff":"UP","core":"UP","ai":"UP","opportunities":"UP"}
free -h                                              # memoria; "available" deve ficar acima de ~500 MB
df -h /                                              # disco
```

De fora, no seu PC: `curl.exe -s https://upply.app.br/api/health`

Logs de um servico (ultimos 50 registros, ou acompanhar ao vivo com `-f`):

```bash
sudo journalctl -u upply-bff --no-pager -n 50
sudo journalctl -u upply-core -f
```

Falhas de login Google aparecem no log do BFF como `Login Google falhou: ...` com o motivo.

Reiniciar: `sudo systemctl restart upply-bff` (ou `upply-core`, `upply-ai`, `upply-opportunities`, `caddy`). Ao reiniciar tudo, espere uns 60 a 90 s ate o health ficar `UP` (1 vCPU).

## 4. Atualizar o codigo

Regra de ouro: o build e feito **no seu PC** (a VPS tem pouca memoria para compilar) e os arquivos prontos sao enviados por `scp`.

> **ATENCAO: o ambiente local usa o MESMO banco da producao** (`DB_URL` do seu `.env` aponta para o Supabase). Testar localmente cria, altera e apaga dados reais, e migracoes do Flyway rodadas no seu PC ja valem em producao. Para testar sem risco, crie um segundo projeto Supabase de desenvolvimento e use o `DB_URL` dele no `.env` local.

### 4.1 Mudou so o front (telas, textos, estilos)

No PowerShell do Windows, na pasta do projeto:

```powershell
cd "C:\Users\Riva\OneDrive\Área de Trabalho\Upply\web"
npm run build          # tem que terminar sem erro
scp -r -i "$env:USERPROFILE\.ssh\upply_vps" -P 22022 dist upply@143.95.189.70:/opt/upply/web-new
```

Na VPS (troca rapida, sem derrubar nada):

```bash
sudo chmod -R a+rX /opt/upply/web-new        # sem isso o Caddy responde 403
mv /opt/upply/web /opt/upply/web-old && mv /opt/upply/web-new /opt/upply/web && rm -rf /opt/upply/web-old
```

Confira no navegador (Ctrl+F5). Nao precisa reiniciar nada.

### 4.2 Mudou o backend (Java)

1. **Pare os servicos locais** para o Windows nao travar os jars (se estiverem rodando):
   ```powershell
   cd "C:\Users\Riva\OneDrive\Área de Trabalho\Upply"
   .\run-local.ps1 -Stop
   ```
2. **Compile e rode os testes** (se algum teste falhar, nao envie):
   ```powershell
   $env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Microsoft\jdk-21*" | Select-Object -First 1).FullName
   $env:Path = "$env:JAVA_HOME\bin;C:\Tools\apache-maven-3.9.16\bin;$env:Path"
   mvn -B -f services/pom.xml package
   ```
   Os jars ficam em `services\<servico>\target\upply-<servico>-0.1.0.jar`. (O `-DskipTests` pula os testes; so use se souber o que esta fazendo.)
3. **Guarde o jar atual na VPS** (para poder voltar atras), na VPS:
   ```bash
   cp /opt/upply/upply-bff-0.1.0.jar /opt/upply/upply-bff-0.1.0.jar.bak     # troque "bff" pelo servico alterado
   ```
4. **Envie so o(s) jar(s) alterado(s)** (exemplo: bff e core):
   ```powershell
   foreach ($s in 'bff','core') {
     scp -i "$env:USERPROFILE\.ssh\upply_vps" -P 22022 "services\$s\target\upply-$s-0.1.0.jar" upply@143.95.189.70:/opt/upply/
   }
   ```
5. **Reinicie so o que mudou**, na VPS. Ordem se for mais de um: `core`, depois `ai` e `opportunities`, por ultimo `bff`.
   ```bash
   sudo systemctl restart upply-core
   sleep 30
   sudo systemctl restart upply-bff
   sleep 40
   curl -s http://127.0.0.1:8080/api/health; echo
   ```
6. Se o health nao ficar `UP`, veja o log (`journalctl -u upply-<servico> -n 50`) e, se preciso, **volte atras**:
   ```bash
   cp /opt/upply/upply-bff-0.1.0.jar.bak /opt/upply/upply-bff-0.1.0.jar && sudo systemctl restart upply-bff
   ```

Mudancas no banco (novas migracoes `V5__...sql` etc.) rodam sozinhas quando o `core` inicia, no banco de producao. Faca backup antes (secao 6) e prefira migracoes que nao apagam dados.

### 4.3 Mudou uma variavel de ambiente ou uma chave

Edite so no servidor (nunca no codigo nem no chat):

```bash
sudo nano /etc/upply/upply.env      # salvar: Ctrl+O, Enter; sair: Ctrl+X
```

Regras do arquivo: sem aspas, sem espaco em volta do `=`. Depois reinicie os servicos que usam a variavel (na duvida, reinicie os 4):

| Variavel | Quem usa |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | core |
| `GEMINI_API_KEY`, `GEMINI_*` | ai |
| `JSEARCH_API_KEY`, `JSEARCH_*`, `OPPORTUNITIES_PER_*` | opportunities |
| `GOOGLE_*`, `ALLOWED_ORIGINS`, `FRONTEND_URL`, `COOKIE_SECURE`, `TRUST_PROXY` | bff |
| `INTERNAL_API_KEY` | bff **e** core (troque nos dois) |

Para conferir sem mostrar segredos: `sudo awk -F= '!/^#/ && NF {print $1, ($2=="" ? "VAZIO" : "ok")}' /etc/upply/upply.env`

Trocar uma chave de API de verdade (por vazamento, por exemplo): gere a nova no provedor, atualize o arquivo, reinicie e so entao revogue a antiga.

### 4.4 Mudou o Caddy (dominio, cabecalhos, rotas)

```bash
sudo nano /etc/caddy/Caddyfile
sudo caddy validate --config /etc/caddy/Caddyfile && sudo systemctl reload caddy
```

### 4.5 Aviso: as chaves SSH e a frase-senha

O `scp` e o `ssh` pedem a frase-senha a cada comando. Para digitar uma vez so por sessao (PowerShell, uma vez como administrador para ligar o servico):

```powershell
Get-Service ssh-agent | Set-Service -StartupType Manual; Start-Service ssh-agent
ssh-add "$env:USERPROFILE\.ssh\upply_vps"
```

## 5. Problemas ja encontrados e como resolver

| Sintoma | Causa | O que fazer |
|---|---|---|
| `ssh: Connection refused` na porta 22 | O SSH desta VPS esta na porta **22022** | Use `-p 22022` |
| `Permission denied (publickey)` | Chave errada, frase-senha errada, ou entrou como `root` | Use `upply@...` e a chave `upply_vps`; digite a frase-senha certa |
| Site responde **403 Forbidden** | O Caddy nao consegue ler `/opt/upply/web` | `sudo chmod -R a+rX /opt/upply/web` |
| Login Google: `redirect_uri_mismatch` | O endereco de retorno nao esta cadastrado no cliente OAuth (ou ainda propagando) | Google Cloud > Clientes > "Upply local": a URI `https://upply.app.br/api/auth/google/callback` deve estar nos redirecionamentos, e `https://upply.app.br` nas origens. Aguarde ate algumas horas apos salvar |
| Login Google: "Nao foi possivel entrar agora" | Erro no servidor depois do Google. Veja `journalctl -u upply-bff \| grep "Login Google falhou"` | `invalid_client` = `GOOGLE_CLIENT_SECRET` errado (35 caracteres, comeca com `GOCSPX-`); erro em `/internal/users/upsert` = problema no core/banco |
| Login Google: "acesso bloqueado / app nao verificado" | App voltou para "Testando" | Google Cloud > Google Auth Platform > Publico-alvo: deve estar **Em producao** |
| `/api/health` com algum servico `DOWN` | Servico parado ou sem memoria | `systemctl status upply-<servico>`; log; `free -h`; reinicie |
| Servico morre sozinho / sem memoria | 2 GB e o limite (4 JVMs enxutas) | `free -h`, `dmesg \| grep -i kill`; nao aumente `-Xmx` sem necessidade; considere um plano maior |
| `sudo: unable to resolve host` | Nome da maquina fora do `/etc/hosts` | Ja corrigido; aviso inofensivo |
| IA ou vagas respondem 503 | Chave vazia/invalida ou cota esgotada (Gemini/JSearch) | Confira a chave e os limites no painel do provedor; os tetos diarios/mensais estao em `application.yml` |
| Tudo esta fora do ar apos reinicio da VPS | Servicos sobem sozinhos, mas levam 60 a 90 s | Aguarde e confira a secao 3 |

## 6. Backup

O banco fica no Supabase (nao na VPS). Para uma copia:

- Pelo painel: projeto Supabase > *Database* > *Backups* (o plano gratuito pode nao incluir backups automaticos: confira).
- Por linha de comando, no seu PC, com o cliente `pg_dump` instalado e a mesma conexao do `DB_URL` (formato `postgresql://USUARIO:SENHA@aws-0-us-east-1.pooler.supabase.com:5432/postgres`):
  ```powershell
  pg_dump "postgresql://USUARIO:SENHA@aws-0-us-east-1.pooler.supabase.com:5432/postgres" --schema=core -f upply-backup.sql
  ```
  O arquivo tem dados pessoais: guarde em local protegido e apague quando nao precisar.

O front e os jars podem sempre ser refeitos a partir do codigo.

## 7. Parar ou pausar a VPS

Ha tres niveis. Escolha conforme o que quer.

### 7.1 Tirar o site do ar por um tempo (continua pagando)

Na VPS:

```bash
sudo systemctl stop caddy upply-bff upply-ai upply-opportunities upply-core
sudo systemctl disable caddy upply-bff upply-ai upply-opportunities upply-core     # nao sobem sozinhos apos reiniciar
```

Para religar: `enable --now` nos mesmos nomes (ordem: `upply-core`, `upply-ai`, `upply-opportunities`, `upply-bff`, `caddy`) e confira a secao 3.

**Isso nao reduz custo**: a HostGator cobra a VPS enquanto o plano existir. O Supabase gratuito pausa o banco sozinho apos cerca de 7 dias sem uso (reative pelo painel).

### 7.2 Parar de pagar (cancelar a VPS)

1. Antes: **avise os usuarios** e, se quiser, faca o backup (secao 6).
2. Painel HostGator > Produtos > a VPS > cancelar/desativar a renovacao. **Confira a regra do contrato**: o plano foi contratado a R$ 30/mes por 12 meses; veja no painel se ha reembolso proporcional ou apenas o cancelamento da renovacao automatica, e ate quando ela esta paga.
3. Depois de cancelada, a VPS e **apagada pela HostGator** e tudo nela some (jars, front, `/etc/upply/upply.env`, chaves JWT). Nenhum dado de usuario esta nela (o banco e do Supabase), mas os segredos estao: veja o 7.3.

### 7.3 Encerrar de vez (apagar dados e revogar acessos)

Siga o [ENCERRAMENTO.md](ENCERRAMENTO.md). Na producao atual, os pontos que importam sao:

- [ ] Avisar os usuarios e dar prazo para baixarem os dados (Perfil > Baixar meus dados).
- [ ] **Supabase**: *Settings > General > Delete project* (apaga todos os usuarios, curriculos, vagas e progresso, sem volta).
- [ ] **VPS**: apague o segredo antes de cancelar: `sudo shred -u /etc/upply/upply.env /etc/upply/keys/*` e depois cancele o plano (7.2).
- [ ] **Chaves**: exclua a `GEMINI_API_KEY` (AI Studio) e a do JSearch (RapidAPI), cancele a assinatura do JSearch.
- [ ] **Google**: exclua o cliente OAuth e encerre o projeto `upply-514101` (30 dias de recuperacao).
- [ ] **Dominio**: no Registro.br, desligue a renovacao (ele expira em 08/11/2027) ou aponte o DNS para outro lugar. Nao deixe o dominio apontando para um IP que nao e mais seu.
- [ ] **Seu PC**: apague `.env`, `.keys/`, `upply-backup.sql` e a chave `upply_vps` (e a `upply_vps.pub`).
- [ ] Avise quem pediu exclusao de dados que foi concluida.

## 8. Rotina e custos

| Item | Frequencia | O que fazer |
|---|---|---|
| Atualizacoes de seguranca do Ubuntu | automatica | Nada (unattended-upgrades). De vez em quando: `sudo apt update && sudo apt upgrade` e, se pedir, `sudo reboot` |
| Certificado HTTPS | automatica | O Caddy renova sozinho (portas 80 e 443 abertas) |
| Conferir saude | semanal | Secao 3 |
| Cotas Gemini/JSearch | conforme o uso | Paineis dos provedores |
| Banco pausado (Supabase gratuito) | se ficar ~7 dias sem acessos | Reativar pelo painel |

Custos conhecidos: VPS HostGator (contrato de 12 meses, R$ 30/mes, confirme condicoes e renovacao); dominio `upply.app.br` (renovacao anual no Registro.br). Servicos gratuitos: Supabase, Google Cloud (OAuth), Gemini e JSearch nos planos gratuitos, certificado HTTPS.

## 9. Seguranca: o que nunca fazer

- Nao envie para ninguem nem coloque em repositorio: `.env`, `.keys/`, `/etc/upply/upply.env`, a chave privada `upply_vps`.
- Nao ative `SPRING_PROFILES_ACTIVE=dev` nem `DEV_LOGIN_ENABLED=true` na VPS: isso liberaria login sem senha para qualquer e-mail. Eles so existem para uso local.
- Nao abra outras portas no firewall sem necessidade.
- Se uma chave de API foi colada em chat, e-mail ou print, considere-a vazada: gere outra e revogue a antiga.
