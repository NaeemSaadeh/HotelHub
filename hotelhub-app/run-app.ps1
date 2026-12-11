param([string]$Today, [string]$JdkHome)

$ErrorActionPreference = 'Stop'
$repo = Split-Path $PSScriptRoot -Parent
$tools = Join-Path (Split-Path $repo -Parent) 'hotelhub-tools'
if (!$JdkHome) {
    $portable = Get-ChildItem -LiteralPath $tools -Directory -Filter 'jdk-17*' -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($portable) { $JdkHome = $portable.FullName } else { $JdkHome = $env:JAVA_HOME }
}
if (!$JdkHome -or !(Test-Path -LiteralPath (Join-Path $JdkHome 'bin/java.exe'))) {
    throw 'Provide -JdkHome with a Java 17 installation.'
}
$release = Get-Content -LiteralPath (Join-Path $JdkHome 'release')
if (($release -join "`n") -notmatch 'JAVA_VERSION="17[."]') {
    throw 'Run this application with Java 17.'
}
$classes = Join-Path $PSScriptRoot 'target/classes'
if (!(Test-Path -LiteralPath (Join-Path $classes 'hotelhub/Main.class'))) {
    throw 'First run .\hotelhub-app\run-tests.ps1 to compile and test the application.'
}
$arguments = @('-cp', $classes, 'hotelhub.Main', (Join-Path $repo 'rooms.txt'))
if ($Today) { $arguments += $Today }
& (Join-Path $JdkHome 'bin/java.exe') @arguments
if ($LASTEXITCODE -ne 0) { throw 'HotelHub exited with an error.' }
