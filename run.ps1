# ============================================================================
# LNCT Lost & Found Portal — Windows Build & Run Script
# ============================================================================
$ErrorActionPreference = "Stop"
$RootDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $RootDir

function Resolve-JavaBin($ToolName) {
    $cmd = Get-Command $ToolName -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $jdkCandidates = Get-ChildItem "C:\Program Files\Java" -Directory -ErrorAction SilentlyContinue |
        Where-Object { Test-Path (Join-Path $_.FullName "bin\$ToolName.exe") } |
        Sort-Object Name -Descending
    if ($jdkCandidates) {
        return (Join-Path $jdkCandidates[0].FullName "bin\$ToolName.exe")
    }
    throw "Could not find $ToolName. Please install JDK 17+ and ensure bin is on PATH."
}

$Javac = Resolve-JavaBin "javac"
$Java  = Resolve-JavaBin "java"

Write-Host "Using compiler: $Javac" -ForegroundColor Cyan
New-Item -ItemType Directory -Force -Path "backend\out","uploads","data" | Out-Null

$JavaSources = Get-ChildItem -Path "backend\src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
& $Javac -encoding UTF-8 -d "backend\out" $JavaSources
if ($LASTEXITCODE -ne 0) {
    throw "Java compilation failed."
}
Write-Host "Compilation successful. Starting server..." -ForegroundColor Green

$Classpath = "backend\out"
if (Test-Path "lib") {
    $Jars = Get-ChildItem "lib" -Filter "*.jar" | ForEach-Object { $_.FullName }
    if ($Jars) { $Classpath = ($Classpath + ";" + ($Jars -join ";")) }
}

& $Java -cp $Classpath com.campus.lostfound.Main
