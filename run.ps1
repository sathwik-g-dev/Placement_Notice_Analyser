$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$mavenHome = Join-Path $PSScriptRoot '.tools\apache-maven-3.9.16'
$mavenCommand = Join-Path $mavenHome 'bin\mvn.cmd'
if (-not (Test-Path -LiteralPath $mavenCommand)) {
    Write-Error 'The project-local Maven files are missing. Re-download the Apache Maven binary ZIP and extract it into the .tools folder.'
    exit 1
}

# The Oracle Java path shim can precede a newly installed JDK on Windows PATH.
# Prefer the project-compatible Temurin JDK 17 when it is installed.
$jdkRoot = 'C:\Program Files\Eclipse Adoptium'
$jdk = Get-ChildItem -LiteralPath $jdkRoot -Directory -Filter 'jdk-17*' -ErrorAction SilentlyContinue |
    Sort-Object Name -Descending |
    Select-Object -First 1

if ($jdk) {
    $env:JAVA_HOME = $jdk.FullName
    $env:Path = "$($jdk.FullName)\bin;$env:Path"
} elseif (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    Write-Error 'Java 17 was not found. Install a JDK 17, then open a new PowerShell window.'
    exit 1
}

& $mavenCommand "-Dmaven.repo.local=$(Join-Path $PSScriptRoot '.tools\m2-repository')" spring-boot:run @args
exit $LASTEXITCODE
