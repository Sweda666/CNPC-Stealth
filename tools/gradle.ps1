param([Parameter(ValueFromRemainingArguments=$true)][string[]]$GradleArgs)
$project = Split-Path $PSScriptRoot -Parent
$launcherCandidates = @($env:CNPC_GRADLE_JAVA_HOME, $env:JAVA_HOME)
$launcherJdk = $launcherCandidates | Where-Object {
    $_ -and (Test-Path -LiteralPath (Join-Path $_ 'bin/java.exe'))
} | Select-Object -First 1
if ($env:CNPC_GRADLE_JAVA_HOME -and $launcherJdk -ne $env:CNPC_GRADLE_JAVA_HOME) {
    throw 'CNPC_GRADLE_JAVA_HOME must point to a JDK containing bin/java.exe.'
}
if ($launcherJdk) { $env:JAVA_HOME = $launcherJdk }
$env:TEMP = Join-Path $project '.tmp'
$env:TMP = $env:TEMP
New-Item -ItemType Directory -Force -Path $env:TEMP | Out-Null
$env:JAVA_OPTS = "$($env:JAVA_OPTS) -Djava.io.tmpdir=$($env:TEMP.Replace('\','/'))"
Push-Location $project
try { & .\gradlew.bat @GradleArgs; exit $LASTEXITCODE } finally { Pop-Location }
