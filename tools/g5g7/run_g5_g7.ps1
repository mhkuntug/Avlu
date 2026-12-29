# Avlu G5-G7 - end-to-end preparation pipeline (ASCII only; Windows PowerShell 5.1).
#
#   Blender decimate (8 jobs) + farm .blend export (7)  ->  prepared_g5_g7 GLBs
#   prepare_g5_g7.py (packer)  ->  build_manifest.py  ->  verify_prepared.py  ->  write_readme.py
#
# Inputs live outside the repository in the prep workspace (%TEMP%\opencode\g5prep):
#   -Extract  extracted packs (run extract_packs.ps1 once)
#   -Work     scratch dir: blender outputs, resized textures, stats, logs
#   -Licenses six CC0 license texts copied by extract_packs.ps1
# Blender 4.2.19 and its embedded Python come from %TEMP%\opencode\g4prep\tools.
# Use -SkipBlender to reuse existing $Work\blender\out + $Work\blender\farm GLBs.
param(
    [string]$Extract = (Join-Path $env:TEMP 'opencode\g5prep\extract'),
    [string]$Work = (Join-Path $env:TEMP 'opencode\g5prep\work'),
    [string]$Licenses = (Join-Path $env:TEMP 'opencode\g5prep\licenses'),
    [string]$Prepared = '',
    [string]$Python = (Join-Path $env:TEMP 'opencode\g4prep\tools\blender-4.2.19-windows-x64\4.2\python\bin\python.exe'),
    [string]$Blender = (Join-Path $env:TEMP 'opencode\g4prep\tools\blender-4.2.19-windows-x64\blender.exe'),
    [switch]$SkipBlender
)

$ErrorActionPreference = 'Continue'
$tools = $PSScriptRoot
$repo = Split-Path -Parent (Split-Path -Parent $tools)
if (-not $Prepared) { $Prepared = Join-Path $repo 'model_sources\prepared_g5_g7' }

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

# ---- input checks -----------------------------------------------------------------------
$packs = @('base_characters', 'outfits_fantasy', 'anim_lib_1', 'anim_lib_2', 'farm_animals', 'animated_animals')
foreach ($p in $packs) {
    if (-not (Test-Path -LiteralPath (Join-Path $Extract $p))) {
        Fail ('missing extracted pack ' + $p + ' under ' + $Extract + '; run tools\g5g7\extract_packs.ps1 first')
    }
}
$licenseNames = @('animated_animals_License.txt', 'anim_lib_1_License.txt', 'anim_lib_2_License.txt',
                  'base_characters_License.txt', 'farm_animals_License.txt', 'outfits_License.txt')
foreach ($lf in $licenseNames) {
    if (-not (Test-Path -LiteralPath (Join-Path $Licenses $lf))) { Fail ('missing license text: ' + $lf) }
}
if (-not (Test-Path -LiteralPath $Python)) { Fail ('python not found: ' + $Python) }
New-Item -ItemType Directory -Force -Path $Work | Out-Null

# ---- 1) Blender: decimate 8 character/outfit/mannequin sources ---------------------------
$outDir = Join-Path $Work 'blender\out'
$farmDir = Join-Path $Work 'blender\farm'
$jobDir = Join-Path $Work 'blender\jobs'

if (-not $SkipBlender) {
    if (-not (Test-Path -LiteralPath $Blender)) { Fail ('blender not found: ' + $Blender) }
    foreach ($d in @($outDir, $farmDir, $jobDir)) { New-Item -ItemType Directory -Force -Path $d | Out-Null }

    $jobs = @(
        @{ id = 'female_peasant';            src = 'outfits_fantasy\Exports\glTF (Godot-Unreal)\Outfits\Female_Peasant.gltf';      all = 0.9;  morph = $true },
        @{ id = 'female_ranger';             src = 'outfits_fantasy\Exports\glTF (Godot-Unreal)\Outfits\Female_Ranger.gltf';       all = 0.52; morph = $true },
        @{ id = 'male_ranger';               src = 'outfits_fantasy\Exports\glTF (Godot-Unreal)\Outfits\Male_Ranger.gltf';         all = 0.45; morph = $true },
        @{ id = 'mannequin_f';               src = 'anim_lib_2\Female Mannequin\Unreal-Godot\Mannequin_F.glb';                    all = 0.8;  morph = $false },
        @{ id = 'superhero_female_full_body'; src = 'base_characters\Base Characters\Godot - UE\Superhero_Female_FullBody.gltf';  plan = @(@{ object = 'Superhero_Female'; ratio = 0.748 }); morph = $true },
        @{ id = 'superhero_male_full_body';  src = 'base_characters\Base Characters\Godot - UE\Superhero_Male_FullBody.gltf';    plan = @(@{ object = 'SuperHero_Male'; ratio = 0.81 });   morph = $true },
        @{ id = 'ual1_standard';             src = 'anim_lib_1\Unreal-Godot\UAL1_Standard.glb';                                   all = 0.8;  morph = $false },
        @{ id = 'ual2_standard';             src = 'anim_lib_2\Unreal-Godot\UAL2_Standard.glb';                                   all = 0.8;  morph = $false }
    )
    foreach ($j in $jobs) {
        $src = Join-Path $Extract $j.src
        if (-not (Test-Path -LiteralPath $src)) { Fail ('missing decimate source: ' + $src) }
        $dst = Join-Path $outDir ($j.id + '.glb')
        $summary = Join-Path $outDir ($j.id + '.json')
        $job = [ordered]@{ id = $j.id; src = $src; dst = $dst; morph = [bool]$j.morph; summary = $summary }
        if ($j.ContainsKey('plan')) { $job['plan'] = $j.plan } else { $job['all'] = $j.all }
        $jobPath = Join-Path $jobDir ($j.id + '.json')
        $jobText = ($job | ConvertTo-Json -Depth 6)
        [IO.File]::WriteAllText($jobPath, $jobText, (New-Object System.Text.UTF8Encoding($false)))
        $log = Join-Path $Work ('blender\decimate_' + $j.id + '.log')
        Invoke-Tool ('blender decimate ' + $j.id) $Blender @('-b', '--factory-startup', '--python-exit-code', '1', '--python', (Join-Path $tools 'blender_decimate.py'), '--', '--job', $jobPath) $log 20
        if (-not (Test-Path -LiteralPath $dst)) { Fail ('blender decimate produced no GLB: ' + $dst) }
    }

    # farm .blend -> animated GLB (one Blender process per file; actions on NLA tracks)
    foreach ($name in @('Cow', 'Horse', 'Llama', 'Pig', 'Pug', 'Sheep', 'Zebra')) {
        $lid = $name.ToLower()
        $src = Join-Path $Extract ('farm_animals\blends\' + $name + '.blend')
        if (-not (Test-Path -LiteralPath $src)) { Fail ('missing farm blend: ' + $src) }
        $dst = Join-Path $farmDir ($lid + '.glb')
        $summary = Join-Path $farmDir ($lid + '.json')
        $log = Join-Path $Work ('blender\farm_' + $lid + '.log')
        Invoke-Tool ('blender farm ' + $name) $Blender @('-b', '--factory-startup', '--python-exit-code', '1', '--python', (Join-Path $tools 'blender_export_farm.py'), '--', '--src', $src, '--dst', $dst, '--summary', $summary) $log 20
        if (-not (Test-Path -LiteralPath $dst)) { Fail ('blender farm export produced no GLB: ' + $dst) }
    }
}

# ---- 2) packer: 70 GLBs + licenses + prepared_stats.json --------------------------------
$packScript = Join-Path $tools 'prepare_g5_g7.py'
$packLog = Join-Path $Work 'pack_run.log'
Invoke-Tool 'packer' $Python @($packScript, '--extract', $Extract, '--work', $Work, '--out', $Prepared, '--licenses', $Licenses, '--resize-script', (Join-Path $tools 'resize_textures.ps1')) $packLog 25
Get-Content -LiteralPath $packLog | Select-String -Pattern '^AVLU_(JOBS|TEXTURES|DONE)' | ForEach-Object { Write-Output ('  ' + $_.Line) }

# ---- 3) manifest: stats <-> disk cross-check + manifest.json -----------------------------
$statsPath = Join-Path $Work 'prepared_stats.json'
Invoke-Tool 'manifest' $Python @((Join-Path $tools 'build_manifest.py'), '--stats', $statsPath, '--prepared', $Prepared) $null 0

# ---- 4) verification: structural + stats + source cross-check + manifest ----------------
$reportPath = Join-Path $Prepared 'VERIFY_REPORT.txt'
$verifyLog = Join-Path $Work 'verify_run.log'
Invoke-Tool 'verify' $Python @((Join-Path $tools 'verify_prepared.py'), '--prepared', $Prepared, '--stats', $statsPath, '--extract', $Extract, '--work', $Work, '--report', $reportPath) $verifyLog 50

# ---- 5) README ---------------------------------------------------------------------------
Invoke-Tool 'readme' $Python @((Join-Path $tools 'write_readme.py'), '--manifest', (Join-Path $Prepared 'manifest.json'), '--out', (Join-Path $Prepared 'README.md')) $null 0

Write-Output('DONE prepared=' + $Prepared)
Get-Content -LiteralPath $reportPath | ForEach-Object { Write-Output ('  ' + $_) }
exit 0
