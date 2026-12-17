# Sobe Postgres (Docker) e os 4 servicos Spring localmente.
# Uso:  .\run-local.ps1          (sobe tudo)
#       .\run-local.ps1 -Stop    (para os servicos Java e o Postgres)
param([switch]$Stop, [switch]$Build)

$root = $PSScriptRoot
Set-Location $root
$pidFile = Join-Path $root ".run-pids"

# O Postgres do Docker so e necessario quando o banco e local (DB_URL em localhost/127.0.0.1).
# Com Supabase (ou outro banco remoto) o Docker nao e usado pelos servicos.
function Test-BancoLocal {
    if (-not (Test-Path ".env")) { return $true }
    $linha = Get-Content ".env" | Where-Object { $_ -match '^\s*DB_URL=' } | Select-Object -First 1
    if (-not $linha) { return $true }
    return ($linha -match 'jdbc:postgresql://(localhost|127\.0\.0\.1)([:/?]|$)')
}


if ($Stop) {
    if (Test-Path $pidFile) {
        Get-Content $pidFile | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }
        Remove-Item $pidFile
    }
    if (Test-BancoLocal) { docker compose --env-file .env -f infra/docker-compose.yml stop }
    return
}

if (-not (Test-Path ".env")) { throw "Crie o .env a partir do .env.example" }
Get-Content ".env" | Where-Object { $_ -match '^\s*[^#=]+=' } | ForEach-Object {
    $k, $v = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($k.Trim(), $v.Trim(), "Process")
}

$env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Microsoft\jdk-21*" | Select-Object -First 1).FullName
$env:Path = "$env:JAVA_HOME\bin;C:\Tools\apache-maven-3.9.16\bin;$env:Path"

if (Test-BancoLocal) {
    docker compose --env-file .env -f infra/docker-compose.yml up -d --wait
} else {
    Write-Host "Banco remoto (DB_URL fora de localhost): Docker nao sera usado."
}

if ($Build -or -not (Test-Path "services\bff\target")) {
    mvn -q -B -f services/pom.xml -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw "Falha no build" }
}

New-Item -ItemType Directory -Force logs | Out-Null
Remove-Item $pidFile -ErrorAction SilentlyContinue
foreach ($s in "core", "ai", "opportunities", "bff") {
    $p = Start-Process "$env:JAVA_HOME\bin\java.exe" `
        -ArgumentList "-Xmx256m", "-jar", "services/$s/target/upply-$s-0.1.0.jar" `
        -WorkingDirectory $root -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput "logs\$s.log" -RedirectStandardError "logs\$s.err.log"
    $p.Id | Add-Content $pidFile
    Write-Host "$s iniciado (PID $($p.Id))"
}
Write-Host "BFF em http://127.0.0.1:8080  (health: /api/health)"
