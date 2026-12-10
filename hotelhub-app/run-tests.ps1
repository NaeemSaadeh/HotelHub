param([string]$JdkHome, [string]$MavenHome)

$ErrorActionPreference = 'Stop'
$tools = Join-Path (Split-Path (Split-Path $PSScriptRoot -Parent) -Parent) 'hotelhub-tools'
if (!$JdkHome) {
    $portable = Get-ChildItem -LiteralPath $tools -Directory -Filter 'jdk-17*' -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($portable) {
        $JdkHome = $portable.FullName
    } else {
        $JdkHome = $env:JAVA_HOME
    }
}
if (!$JdkHome -or !(Test-Path -LiteralPath (Join-Path $JdkHome 'bin/javac.exe'))) {
    throw 'Provide -JdkHome with the path to a JDK 17 installation.'
}
$start = New-Object System.Diagnostics.ProcessStartInfo
$start.FileName = Join-Path $JdkHome 'bin/java.exe'
$start.Arguments = '-version'
$start.UseShellExecute = $false
$start.CreateNoWindow = $true
$start.RedirectStandardError = $true
$process = [System.Diagnostics.Process]::Start($start)
$version = $process.StandardError.ReadToEnd()
$process.WaitForExit()
$versionExit = $process.ExitCode
$process.Dispose()
if ($versionExit -ne 0 -or $version -notmatch 'version "17[."]') {
    throw 'These integrated checks require Java 17. Provide -JdkHome with a JDK 17 path.'
}
Write-Output $version
if (!$MavenHome) {
    $portableMaven = Get-ChildItem -LiteralPath $tools -Directory -Filter 'apache-maven-*' -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($portableMaven) {
        $MavenHome = $portableMaven.FullName
    }
}
if ($MavenHome) {
    $maven = Join-Path $MavenHome 'bin/mvn.cmd'
} else {
    $maven = (Get-Command mvn.cmd -ErrorAction Stop).Source
}
$previousJavaHome = $env:JAVA_HOME
try {
    $env:JAVA_HOME = $JdkHome
    $cache = Join-Path $tools 'm2'
    & $maven -B "-Dmaven.repo.local=$cache" -f (Join-Path $PSScriptRoot 'pom.xml') test
    if ($LASTEXITCODE -ne 0) { throw 'Maven tests failed.' }
} finally {
    $env:JAVA_HOME = $previousJavaHome
}
