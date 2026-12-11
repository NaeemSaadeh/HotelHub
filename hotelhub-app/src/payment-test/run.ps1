param([string]$JdkHome, [string]$MavenHome)

$ErrorActionPreference = 'Stop'
$app = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
& (Join-Path $app 'run-tests.ps1') -JdkHome $JdkHome -MavenHome $MavenHome
