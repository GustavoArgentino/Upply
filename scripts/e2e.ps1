<#
.SYNOPSIS
  Teste de fumaca ponta a ponta da Upply (contra front/BFF ja rodando).
.DESCRIPTION
  Cria dois usuarios descartaveis via dev-login (perfil dev), exercita as rotas
  principais e apaga as contas no final. Nao imprime cookies nem tokens.
  Por padrao NAO gasta cota de Gemini nem de JSearch.
.PARAMETER BaseUrl  URL do front (proxy /api para o BFF). Padrao http://localhost:5173
.PARAMETER ComIA    Faz UMA chamada de glossario ao Gemini (gasta cota).
.PARAMETER ComVagas Faz UMA busca no JSearch (gasta 1 das 200 buscas mensais).
.EXAMPLE
  .\scripts\e2e.ps1
  .\scripts\e2e.ps1 -BaseUrl http://127.0.0.1:8080 -ComIA
#>
param(
    [string]$BaseUrl = 'http://localhost:5173',
    [switch]$ComIA,
    [switch]$ComVagas
)

$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$script:Pass = 0; $script:Fail = 0; $script:Skip = 0

function Write-Result([string]$Status, [string]$Name, [string]$Detail) {
    $color = switch ($Status) { 'PASS' { 'Green' } 'FAIL' { 'Red' } default { 'Yellow' } }
    $line = '[{0}] {1}' -f $Status, $Name
    if ($Detail) { $line += ' -- ' + $Detail }
    Write-Host $line -ForegroundColor $color
}
function Pass([string]$Name) { $script:Pass++; Write-Result 'PASS' $Name '' }
function Fail([string]$Name, [string]$Detail) { $script:Fail++; Write-Result 'FAIL' $Name $Detail }
function Skip([string]$Name, [string]$Why) { $script:Skip++; Write-Result 'SKIP' $Name $Why }

function Check([string]$Name, [bool]$Ok, [string]$Detail) {
    if ($Ok) { Pass $Name } else { Fail $Name $Detail }
}

# Chamada HTTP que nunca lanca por status != 2xx. Retorna Status, Content e Json (ou $null).
function Call {
    param([string]$Method, [string]$Path, $Session, $Body = $null, [bool]$Csrf = $true)
    $headers = @{}
    if ($Csrf -and $Method -notin @('GET', 'HEAD', 'OPTIONS')) { $headers['X-Upply-Client'] = 'web' }
    $p = @{
        Uri = $BaseUrl + $Path; Method = $Method; Headers = $headers
        UseBasicParsing = $true; TimeoutSec = 90
    }
    if ($Session) {
        if (-not $Csrf) {
            # No PowerShell 5.1, cabecalhos de chamadas anteriores ficam gravados na sessao e vazariam para este teste.
            # Para validar a ausencia do cabecalho, usa uma sessao nova que copia so os cookies.
            $clean = New-Object Microsoft.PowerShell.Commands.WebRequestSession
            foreach ($c in $Session.Cookies.GetCookies([uri]$BaseUrl)) { $clean.Cookies.Add($c) }
            $p['WebSession'] = $clean
        } else {
            $p['WebSession'] = $Session
        }
    }
    if ($null -ne $Body) {
        $json = if ($Body -is [string]) { $Body } else { ConvertTo-Json -InputObject $Body -Depth 8 -Compress }
        $p['Body'] = [System.Text.Encoding]::UTF8.GetBytes($json)
        $p['ContentType'] = 'application/json; charset=utf-8'
    }
    $status = 0; $content = ''
    try {
        $r = Invoke-WebRequest @p
        $status = [int]$r.StatusCode
        $content = [string]$r.Content
    } catch [System.Net.WebException] {
        $resp = $_.Exception.Response
        if ($null -eq $resp) { return [pscustomobject]@{ Status = 0; Content = $_.Exception.Message; Json = $null } }
        $status = [int]$resp.StatusCode
        try {
            $sr = New-Object System.IO.StreamReader($resp.GetResponseStream(), [System.Text.Encoding]::UTF8)
            $content = $sr.ReadToEnd(); $sr.Close()
        } catch { }
    }
    $obj = $null
    if ($content) { try { $obj = $content | ConvertFrom-Json } catch { } }
    [pscustomobject]@{ Status = $status; Content = $content; Json = $obj }
}

function Expect([string]$Name, $Resp, [int[]]$Codes) {
    Check $Name ($Codes -contains $Resp.Status) ("esperado {0}, veio {1}" -f ($Codes -join '/'), $Resp.Status)
}

function Login([string]$Email, [string]$Name) {
    $s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $r = Call POST '/api/auth/dev-login' $s @{ email = $Email; name = $Name }
    if ($r.Status -ne 200) { return @{ Session = $null; Resp = $r } }
    return @{ Session = $s; Resp = $r }
}

# Copia o cookie de sessao para outra sessao (sem exibir o valor), para provar que a conta sumiu.
function CloneSession($Session) {
    $c = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    foreach ($ck in $Session.Cookies.GetCookies([Uri]$BaseUrl)) { $c.Cookies.Add([Uri]$BaseUrl, $ck) }
    return $c
}

$stamp = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
$emailA = "e2e-a-$stamp@teste.local"
$emailB = "e2e-b-$stamp@teste.local"
$sa = $null; $sb = $null
$accountMissing = $false
$staleA = $null; $staleB = $null

Write-Host "Upply e2e -> $BaseUrl" -ForegroundColor Cyan
Write-Host ("ComIA={0}  ComVagas={1}" -f [bool]$ComIA, [bool]$ComVagas)
Write-Host ''

try {
    # ---------- 1. Saude ----------
    Write-Host '== Saude =='
    $h = Call GET '/api/health' $null
    if ($h.Status -ne 200 -or $null -eq $h.Json) {
        Fail 'GET /api/health' ("status {0}; o BFF/front esta no ar em {1}?" -f $h.Status, $BaseUrl)
        throw 'Sem BFF, nao ha como continuar.'
    }
    foreach ($svc in 'bff', 'core', 'ai', 'opportunities') {
        Check "saude: $svc UP" ($h.Json.$svc -eq 'UP') ("valor: " + $h.Json.$svc)
    }

    # ---------- 2. Protecao ----------
    Write-Host '== Autenticacao e CSRF =='
    foreach ($path in '/api/me', '/api/profile', '/api/resumes', '/api/progress', '/api/jobs/saved', '/api/ai/status', '/api/opportunities/status') {
        Expect "sem login: GET $path = 401" (Call GET $path $null) @(401)
    }
    $noCsrf = Call POST '/api/auth/dev-login' $null @{ email = $emailA; name = 'E2E A' } $false
    Expect 'POST dev-login sem X-Upply-Client = 403' $noCsrf @(403)

    # ---------- 3. Login ----------
    $la = Login $emailA 'E2E A'
    $lb = Login $emailB 'E2E B'
    Check 'dev-login usuario A' ($null -ne $la.Session) ("status " + $la.Resp.Status + " (perfil dev ativo?)")
    Check 'dev-login usuario B' ($null -ne $lb.Session) ("status " + $lb.Resp.Status)
    if ($null -eq $la.Session -or $null -eq $lb.Session) { throw 'Login de teste falhou; abortando.' }
    $sa = $la.Session; $sb = $lb.Session

    $meA = Call GET '/api/me' $sa
    Expect 'GET /api/me (A) = 200' $meA @(200)
    Check 'GET /api/me devolve o e-mail de A' ($meA.Json -and $meA.Json.email -eq $emailA) 'e-mail diferente'
    Expect 'POST /api/progress sem X-Upply-Client = 403' (Call POST '/api/progress' $sa @{ kind = 'checklist'; ref = 'x'; done = $true } $false) @(403)

    # ---------- 4. Perfil ----------
    Write-Host '== Perfil =='
    $prof = @{ ageRange = '16-17'; education = 'Ensino medio'; goal = 'Primeiro emprego'
               interests = @('Tecnologia', 'Atendimento'); skills = @('Comunicacao'); onboardingCompleted = $true }
    Expect 'PUT /api/profile = 200' (Call PUT '/api/profile' $sa $prof) @(200)
    $gp = Call GET '/api/profile' $sa
    Check 'GET /api/profile devolve o que foi salvo' ($gp.Status -eq 200 -and $gp.Json.goal -eq 'Primeiro emprego' -and $gp.Json.onboardingCompleted -eq $true) "status $($gp.Status)"
    $gpB = Call GET '/api/profile' $sb
    Check 'perfil de B nao herda o de A' ($gpB.Status -eq 200 -and $gpB.Json.goal -ne 'Primeiro emprego') "status $($gpB.Status)"

    # ---------- 5. Curriculo ----------
    Write-Host '== Curriculo =='
    $title = 'Meu curr' + [char]0x00ED + 'culo E2E'
    $resume = @{ title = $title; template = 'classico'; accentColor = '#861BEE'
                 content = @{ nome = 'E2E A'; resumo = 'Teste automatizado' } }
    $cr = Call POST '/api/resumes' $sa $resume
    Expect 'POST /api/resumes = 201' $cr @(201)
    $rid = if ($cr.Json) { $cr.Json.id } else { $null }
    if ($rid) {
        $lr = Call GET '/api/resumes' $sa
        $found = $false
        if ($lr.Json) { foreach ($i in @($lr.Json)) { if ($i.id -eq $rid) { $found = $true } } }
        Check 'GET /api/resumes lista o criado' ($lr.Status -eq 200 -and $found) "status $($lr.Status)"
        $resume.title = 'Editado E2E'; $resume.template = 'moderno'; $resume.accentColor = '#112233'
        $ur = Call PUT "/api/resumes/$rid" $sa $resume
        Check 'PUT /api/resumes/{id} edita' ($ur.Status -eq 200 -and $ur.Json.title -eq 'Editado E2E') "status $($ur.Status)"
        $bad = @{ title = 'x'; template = 'classico'; accentColor = 'vermelho'; content = @{} }
        Expect 'POST /api/resumes com cor invalida = 400' (Call POST '/api/resumes' $sa $bad) @(400)
        Expect 'B GET curriculo de A = 404' (Call GET "/api/resumes/$rid" $sb) @(404)
        Expect 'B PUT curriculo de A = 404' (Call PUT "/api/resumes/$rid" $sb $resume) @(404)
        Expect 'B DELETE curriculo de A = 404' (Call DELETE "/api/resumes/$rid" $sb) @(404)
        $lb2 = Call GET '/api/resumes' $sb
        Check 'B nao ve curriculos de A' ($lb2.Status -eq 200 -and @($lb2.Json).Count -eq 0) "status $($lb2.Status)"
        Expect 'A ainda le o proprio curriculo apos tentativa de B' (Call GET "/api/resumes/$rid" $sa) @(200)
        Expect 'A DELETE curriculo = 204' (Call DELETE "/api/resumes/$rid" $sa) @(204)
        Expect 'GET curriculo apagado = 404' (Call GET "/api/resumes/$rid" $sa) @(404)
    } else {
        Fail 'curriculo: sem id para continuar' 'POST nao devolveu id'
    }

    # ---------- 6. Progresso ----------
    Write-Host '== Progresso =='
    $ref = "e2e-$stamp"
    Expect 'POST /api/progress marcar = 201' (Call POST '/api/progress' $sa @{ kind = 'checklist'; ref = $ref; done = $true }) @(201)
    $pg = Call GET '/api/progress' $sa
    $it = $null; if ($pg.Json) { $it = @($pg.Json.items) | Where-Object { $_.ref -eq $ref } | Select-Object -First 1 }
    Check 'progresso: item aparece marcado' ($it -and $it.done -eq $true) "status $($pg.Status)"
    Expect 'POST /api/progress desmarcar = 201' (Call POST '/api/progress' $sa @{ kind = 'checklist'; ref = $ref; done = $false }) @(201)
    $pg = Call GET '/api/progress' $sa
    $it = $null; if ($pg.Json) { $it = @($pg.Json.items) | Where-Object { $_.ref -eq $ref } | Select-Object -First 1 }
    Check 'progresso: estado final desmarcado' ($pg.Status -eq 200 -and (-not $it -or $it.done -eq $false)) 'ainda marcado'
    Expect 'POST /api/progress com kind invalido = 400' (Call POST '/api/progress' $sa @{ kind = 'xxx'; ref = $ref; done = $true }) @(400)
    $pgB = Call GET '/api/progress' $sb
    $itB = $null; if ($pgB.Json) { $itB = @($pgB.Json.items) | Where-Object { $_.ref -eq $ref } | Select-Object -First 1 }
    Check 'progresso: B nao ve o de A' ($pgB.Status -eq 200 -and -not $itB) 'vazou'
    $hist = Call GET '/api/progress/history?limit=10' $sa
    Check 'GET /api/progress/history = 200 com eventos' ($hist.Status -eq 200 -and @($hist.Json).Count -ge 2) "status $($hist.Status)"

    # ---------- 7. Vagas salvas ----------
    Write-Host '== Vagas salvas =='
    $job = @{ externalId = "e2e-job-$stamp"; title = 'Jovem Aprendiz E2E'; company = 'Empresa Teste'
              location = 'Sao Paulo'; url = 'https://example.com/vaga/1'; source = 'e2e' }
    $s1 = Call POST '/api/jobs/saved' $sa $job
    Expect 'POST /api/jobs/saved = 201' $s1 @(201)
    $s2 = Call POST '/api/jobs/saved' $sa $job
    Expect 'POST /api/jobs/saved repetido = 200 (idempotente)' $s2 @(200)
    $ls = Call GET '/api/jobs/saved' $sa
    Check 'vagas: so uma copia salva' ($ls.Status -eq 200 -and @($ls.Json).Count -eq 1) "qtde $(@($ls.Json).Count)"
    $jobHttp = $job.Clone(); $jobHttp.externalId = 'e2e-http'; $jobHttp.url = 'http://example.com/vaga'
    Expect 'vaga com url http = 400' (Call POST '/api/jobs/saved' $sa $jobHttp) @(400)
    $jobLocal = $job.Clone(); $jobLocal.externalId = 'e2e-local'; $jobLocal.url = 'https://localhost/vaga'
    Expect 'vaga com url localhost = 400' (Call POST '/api/jobs/saved' $sa $jobLocal) @(400)
    $lsB = Call GET '/api/jobs/saved' $sb
    Check 'vagas: B nao ve as de A' ($lsB.Status -eq 200 -and @($lsB.Json).Count -eq 0) "status $($lsB.Status)"
    if ($s1.Json -and $s1.Json.id) {
        Expect 'vagas: B DELETE vaga de A = 404' (Call DELETE "/api/jobs/saved/$($s1.Json.id)" $sb) @(404)
        Expect 'vagas: A DELETE propria vaga = 204' (Call DELETE "/api/jobs/saved/$($s1.Json.id)" $sa) @(204)
    }

    # ---------- 8. IA ----------
    Write-Host '== IA =='
    $ai = Call GET '/api/ai/status' $sa
    Check 'GET /api/ai/status = 200' ($ai.Status -eq 200 -and $null -ne $ai.Json) "status $($ai.Status)"
    $aiOn = [bool]($ai.Json -and $ai.Json.configured)
    Write-Host ("   Gemini configurado: {0}" -f $aiOn)
    if (-not $ComIA) {
        Skip 'chamada de glossario (Gemini)' 'passe -ComIA para gastar cota'
    } elseif (-not $aiOn) {
        Skip 'chamada de glossario (Gemini)' 'GEMINI_API_KEY nao configurada'
    } else {
        $g = Call POST '/api/ai/glossary' $sa @{ term = 'Soft skills' }
        if ($g.Status -eq 429 -or $g.Status -eq 503) { Skip 'chamada de glossario (Gemini)' "indisponivel/limite (status $($g.Status))" }
        else { Check 'POST /api/ai/glossary = 200 com explicacao' ($g.Status -eq 200 -and [bool]$g.Json.explanation) "status $($g.Status)" }
    }

    # ---------- 9. Vagas (JSearch) ----------
    Write-Host '== Oportunidades =='
    $op = Call GET '/api/opportunities/status' $sa
    Check 'GET /api/opportunities/status = 200' ($op.Status -eq 200 -and $null -ne $op.Json) "status $($op.Status)"
    $opOn = [bool]($op.Json -and $op.Json.configured)
    Write-Host ("   JSearch configurado: {0}" -f $opOn)
    if (-not $ComVagas) {
        Skip 'busca de vagas (JSearch)' 'passe -ComVagas para gastar 1 busca do mes'
    } elseif (-not $opOn) {
        Skip 'busca de vagas (JSearch)' 'JSEARCH_API_KEY nao configurada'
    } else {
        $sr = Call POST '/api/opportunities/search' $sa @{ query = 'jovem aprendiz'; location = 'Sao Paulo'; type = 'apprenticeship' }
        if ($sr.Status -eq 429 -or $sr.Status -eq 503) { Skip 'busca de vagas (JSearch)' "indisponivel/limite (status $($sr.Status))" }
        else { Check 'POST /api/opportunities/search = 200 com results' ($sr.Status -eq 200 -and $null -ne $sr.Json.results) "status $($sr.Status)" }
    }

    # ---------- 10. Conta: exportar ----------
    Write-Host '== Conta (LGPD) =='
    $ex = Call GET '/api/account/export' $sa
    if ($ex.Status -eq 404) {
        $accountMissing = $true
        Skip 'GET /api/account/export' 'ainda nao implementado'
    } else {
        Check 'GET /api/account/export = 200' ($ex.Status -eq 200 -and $ex.Content.Length -gt 2) "status $($ex.Status)"
        Check 'exportacao contem o e-mail de A e nao o de B' ($ex.Content.Contains($emailA) -and -not $ex.Content.Contains($emailB)) 'conteudo inesperado'
    }
    $staleA = CloneSession $sa
    $staleB = CloneSession $sb
}
catch {
    Fail 'execucao interrompida' $_.Exception.Message
}
finally {
    # Limpeza: sempre tenta apagar as contas de teste.
    Write-Host '== Limpeza =='
    foreach ($pair in @(@('A', $sa), @('B', $sb))) {
        $who = $pair[0]; $sess = $pair[1]
        if ($null -eq $sess) { continue }
        $d = Call DELETE '/api/account' $sess
        if ($d.Status -eq 404) {
            $accountMissing = $true
            Skip "DELETE /api/account ($who)" 'ainda nao implementado; conta de teste permanece no banco'
        } else {
            Check "DELETE /api/account ($who) = 204" ($d.Status -eq 204) "status $($d.Status)"
        }
    }
    if (-not $accountMissing -and $staleA) {
        $m = Call GET '/api/me' $staleA
        Check 'depois da exclusao, GET /api/me (A) = 401 ou 404' (@(401, 404) -contains $m.Status) "status $($m.Status)"
        $e = Call GET '/api/account/export' $staleA
        $gone = (@(401, 403, 404) -contains $e.Status) -or ($e.Status -eq 200 -and -not $e.Content.Contains($emailA))
        Check 'depois da exclusao, a exportacao de A nao existe mais' $gone "status $($e.Status)"
        if ($staleB) {
            $mb = Call GET '/api/me' $staleB
            Check 'depois da exclusao, GET /api/me (B) = 401 ou 404' (@(401, 404) -contains $mb.Status) "status $($mb.Status)"
        }
    } elseif ($accountMissing) {
        Skip 'verificacao pos-exclusao' 'rotas /api/account/* ainda nao implementadas'
        Write-Host "   Aviso: sobraram usuarios $emailA e $emailB no banco (apague manualmente)." -ForegroundColor Yellow
    }

    Write-Host ''
    Write-Host ('Resumo: {0} passaram, {1} falharam, {2} pulados' -f $script:Pass, $script:Fail, $script:Skip) -ForegroundColor Cyan
}

if ($script:Fail -gt 0) { exit 1 }
exit 0
