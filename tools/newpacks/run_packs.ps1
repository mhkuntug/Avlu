# Avlu new model packs (2026-12) - end-to-end preparation pipeline (ASCII only; Windows PowerShell 5.1).
#
#   Phase faz1: ultimate_food (.blend -> Blender headless GLB) + kenney_food_kit (GLB -> GLB, colormap embedded)
#               -> prepare_packs.py -> verify_packs.py -> VERIFY_REPORT.txt
#
# Inputs live OUTSIDE the repository in the prep workspace (%TEMP%\opencode\newpacks):
#   -Extract    extracted packs (run tools\newpacks\extract_packs.ps1 first, or pass -SourceRoot)
#   -Work       scratch dir: blender outputs, resized textures, logs
#   -Prepared   default <repo>\model_sources\prepared_packs_2026_12
#   -Licenses   repo model_sources dir holding <pack>\License.txt (CC0 texts)
# Blender 4.2.19 + its embedded Python come from %TEMP%\opencode\g4prep\tools (never committed).
# Use -SkipExport to reuse existing $Work\blender\ultimate_food GLBs.
param(
    [string]$Phase = 'faz1',
    [string]$Extract = (Join-Path $env:TEMP 'opencode\newpacks\extract'),
    [string]$Work = (Join-Path $env:TEMP 'opencode\newpacks\work'),
    [string]$SourceRoot = '',
    [string]$Prepared = '',
    [string]$Licenses = '',
    [string]$Python = (Join-Path $env:TEMP 'opencode\g4prep\tools\blender-4.2.19-windows-x64\4.2\python\bin\python.exe'),
    [string]$Blender = (Join-Path $env:TEMP 'opencode\g4prep\tools\blender-4.2.19-windows-x64\blender.exe'),
    [switch]$SkipExport
)

$ErrorActionPreference = 'Continue'
$tools = $PSScriptRoot
$repo = Split-Path -Parent (Split-Path -Parent $tools)
if (-not $Prepared) { $Prepared = Join-Path $repo 'model_sources\prepared_packs_2026_12' }
if (-not $Licenses) { $Licenses = Join-Path $repo 'model_sources' }

function Fail([string]$message) {
    Write-Output ('FAILED: ' + $message)
    exit 1
}

function Show-Tail([string]$path, [int]$lines) {
    if (Test-Path -LiteralPath $path) {
        Get-Content -LiteralPath $path -Tail $lines | ForEach-Object { Write-Output ('  | ' + $_) }
    }
}

function Invoke-Tool([string]$label, [string]$exe, [string[]]$toolArgs, [string]$logPath, [int]$tailOnError) {
    Write-Output ('STEP ' + $label)
    if ($logPath) {
        & $exe @toolArgs 2>&1 | Out-File -FilePath $logPath -Encoding utf8
        $code = $LASTEXITCODE
        if ($code -ne 0) {
            Show-Tail $logPath $tailOnError
            Fail ($label + ' exited with code ' + $code + ' (log: ' + $logPath + ')')
        }
        return
    }
    & $exe @toolArgs
    $code = $LASTEXITCODE
    if ($code -ne 0) { Fail ($label + ' exited with code ' + $code) }
}

# ---- phase contract ------------------------------------------------------------------------
if ($Phase -ne 'faz1') {
    Fail ('unknown phase ' + $Phase + ' (available: faz1)')
}
$packDirs = @('ultimate_food\blends\Blends', 'kenney_food_kit\Models\GLB format')
$licensePacks = @('ultimate_food', 'kenney_food_kit')

# ---- input checks --------------------------------------------------------------------------
$missing = @()
foreach ($d in $packDirs) {
    if (-not (Test-Path -LiteralPath (Join-Path $Extract $d))) { $missing += $d }
}
if ($missing.Count -gt 0) {
    if ($SourceRoot) {
        $workspace = Split-Path -Parent $Extract
        New-Item -ItemType Directory -Force -Path $workspace | Out-Null
        Invoke-Tool 'extract' 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $tools 'extract_packs.ps1'), '-SourceRoot', $SourceRoot, '-Workspace', $workspace) $null 0
        foreach ($d in $packDirs) {
            if (-not (Test-Path -LiteralPath (Join-Path $Extract $d))) { Fail ('extracted pack dir still missing: ' + (Join-Path $Extract $d)) }
        }
    } else {
        Fail ('missing extracted pack dir(s) ' + ($missing -join ', ') + ' under ' + $Extract + '; run tools\newpacks\extract_packs.ps1 first or pass -SourceRoot')
    }
}
foreach ($p in $licensePacks) {
    $lp = Join-Path $Licenses ($p + '\License.txt')
    if (-not (Test-Path -LiteralPath $lp)) { Fail ('missing license text: ' + $lp) }
}
if (-not (Test-Path -LiteralPath $Python)) { Fail ('python not found: ' + $Python) }
New-Item -ItemType Directory -Force -Path $Work | Out-Null

# ---- 1) Blender: ultimate_food .blend -> static GLBs (103 files, one Blender process) -------
$ufSrc = Join-Path $Extract 'ultimate_food\blends\Blends'
$ufOut = Join-Path $Work 'blender\ultimate_food'
$blendCount = @(Get-ChildItem -LiteralPath $ufSrc -Filter '*.blend' -File).Count
if (-not $SkipExport) {
    if (-not (Test-Path -LiteralPath $Blender)) { Fail ('blender not found: ' + $Blender) }
    New-Item -ItemType Directory -Force -Path $ufOut | Out-Null
    $exportLog = Join-Path $Work 'blender_export_ultimate_food.log'
    Invoke-Tool 'blender export ultimate_food' $Blender @('-b', '--factory-startup', '--python-exit-code', '1', '--python', (Join-Path $tools 'blender_export_static.py'), '--', '--src-dir', $ufSrc, '--dst-dir', $ufOut, '--summary-dir', $ufOut) $exportLog 25
    Get-Content -LiteralPath $exportLog | Select-String -Pattern '^AVLU_STATIC_DONE' | ForEach-Object { Write-Output ('  ' + $_.Line) }
}
$glbCount = @(Get-ChildItem -LiteralPath $ufOut -Filter '*.glb' -File -ErrorAction SilentlyContinue).Count
if ($glbCount -ne $blendCount) { Fail ('Blender export produced ' + $glbCount + '/' + $blendCount + ' GLBs under ' + $ufOut) }
Write-Output ('  ultimate_food work GLBs: ' + $glbCount + '/' + $blendCount)

# ---- 2) packer: prepared GLBs + manifest.json + README.md + licenses/ ---------------------
$packLog = Join-Path $Work 'pack_run.log'
Invoke-Tool 'packer' $Python @((Join-Path $tools 'prepare_packs.py'), '--phase', $Phase, '--extract', $Extract, '--work', $Work, '--out', $Prepared, '--licenses-dir', $Licenses, '--resize-script', (Join-Path $tools 'resize_textures.ps1')) $packLog 30
Get-Content -LiteralPath $packLog | Select-String -Pattern '^AVLU_NP_(START|DONE)' | ForEach-Object { Write-Output ('  ' + $_.Line) }

# ---- 3) verification: structural + source cross-check + manifest consistency ----------------
$reportPath = Join-Path $Prepared 'VERIFY_REPORT.txt'
$verifyLog = Join-Path $Work 'verify_run.log'
Invoke-Tool 'verify' $Python @((Join-Path $tools 'verify_packs.py'), '--prepared', $Prepared, '--extract', $Extract, '--work', $Work, '--report', $reportPath) $verifyLog 50
Get-Content -LiteralPath $reportPath | ForEach-Object { Write-Output ('  ' + $_) }

Write-Output ('DONE prepared=' + $Prepared)
exit 0
