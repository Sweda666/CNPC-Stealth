param(
    [ValidateSet('setup', 'build', 'test', 'client', 'server', 'idea', 'eclipse')]
    [string]$Task = 'build'
)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
New-Item -ItemType Directory -Force '.tools', 'libs' | Out-Null

function Get-Sha256([string]$Path) {
    $stream = [IO.File]::OpenRead((Join-Path $PSScriptRoot $Path))
    $hasher = [Security.Cryptography.SHA256]::Create()
    try { return [BitConverter]::ToString($hasher.ComputeHash($stream)).Replace('-', '') }
    finally { $stream.Dispose(); $hasher.Dispose() }
}
function Expand-Zip([string]$Archive, [string]$Destination) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot $Destination)).TrimEnd('\') + '\'
    [IO.Directory]::CreateDirectory($root) | Out-Null
    $zip = [IO.Compression.ZipFile]::OpenRead((Join-Path $PSScriptRoot $Archive))
    try {
        foreach ($entry in $zip.Entries) {
            $target = [IO.Path]::GetFullPath((Join-Path $root $entry.FullName))
            if (!$target.StartsWith($root, [StringComparison]::OrdinalIgnoreCase)) { throw 'Invalid ZIP path' }
            if (!$entry.Name) { [IO.Directory]::CreateDirectory($target) | Out-Null; continue }
            [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target)) | Out-Null
            [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
        }
    } finally { $zip.Dispose() }
}

function Get-Artifact([string[]]$Urls, [string]$Destination, [string]$Sha256) {
    if ((Test-Path -LiteralPath $Destination) -and
        (!$Sha256 -or (Get-Sha256 $Destination) -eq $Sha256)) { return }
    foreach ($url in $Urls) {
        Write-Host "Downloading $url"
        & curl.exe -fL --retry 2 --connect-timeout 30 --max-time 600 $url -o "$Destination.part"
        if ($LASTEXITCODE -ne 0) { continue }
        if ($Sha256 -and (Get-Sha256 "$Destination.part") -ne $Sha256) { continue }
        Move-Item -LiteralPath "$Destination.part" -Destination $Destination -Force
        return
    }
    throw "Download failed: $Destination. Check the network and rerun dev.ps1."
}

$jdkCandidates = @($env:JAVA_HOME)
$jdkCandidates += @(Get-ChildItem -LiteralPath '.tools/jdk8' -Directory -ErrorAction SilentlyContinue | ForEach-Object FullName)
$jdkCandidates += @(Get-ChildItem -Path "$env:USERPROFILE/.gradle/jdks/temurin-8/*" -Directory -ErrorAction SilentlyContinue | ForEach-Object FullName)
$selectedJdk = $null
foreach ($candidate in $jdkCandidates) {
    if (!$candidate -or !(Test-Path -LiteralPath "$candidate/bin/javac.exe")) { continue }
    if ((Get-Content -LiteralPath "$candidate/release" -ErrorAction SilentlyContinue) -match 'JAVA_VERSION="1\.8\.') {
        $selectedJdk = $candidate; break
    }
}
if (!$selectedJdk) {
    Get-Artifact @('https://api.adoptium.net/v3/binary/latest/8/ga/windows/x64/jdk/hotspot/normal/eclipse') '.tools/jdk8.zip' ''
    Expand-Zip '.tools/jdk8.zip' '.tools/jdk8'
    $selectedJdk = (Get-ChildItem -LiteralPath '.tools/jdk8' -Directory | Select-Object -First 1).FullName
}
$env:JAVA_HOME = $selectedJdk
Write-Host "Using Java 8: $selectedJdk"

if (!(Test-Path -LiteralPath '.tools/gradle-4.10.3/bin/gradle.bat')) {
    Get-Artifact @(
        'https://services.gradle.org/distributions/gradle-4.10.3-bin.zip',
        'https://mirrors.huaweicloud.com/gradle/gradle-4.10.3-bin.zip'
    ) '.tools/gradle-4.10.3-bin.zip' '8626CBF206B4E201ADE7B87779090690447054BC93F052954C78480FA6ED186E'
    Expand-Zip '.tools/gradle-4.10.3-bin.zip' '.tools'
}
Get-Artifact @(
    'https://edge.forgecdn.net/files/2996/912/CustomNPCs_1.12.2-(05Jul20).jar',
    'https://cursemaven.com/curse/maven/custom-npcs-221826/2996912/custom-npcs-221826-2996912.jar'
) 'libs/CustomNPCs_1.12.2-05Jul20.jar' '2759356B95FFB6A88C14997FF508DFE30F66ABAA8E2D8029E18E02DCB57BC8CC'

[string[]]$gradleTasks = @(switch ($Task) {
    'setup' { @('classes', 'configureIdeaLaunches') }
    'build' { @('build') }
    'test' { @('test') }
    'client' { @('runClient') }
    'server' { @('runServer') }
    'idea' { @('configureIdeaLaunches', 'idea') }
    'eclipse' { @('eclipse') }
})
& '.tools/gradle-4.10.3/bin/gradle.bat' @gradleTasks --console=plain
exit $LASTEXITCODE
