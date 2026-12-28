# Avlu G4 Part 2 orchestrator - completes OpenCode's interrupted MegaKit + Ultimate Crops run.
# Single-approval pipeline: preflight -> normalize -> verify -> manifest -> stage sources ->
# update docs -> create branch, commit, push. Never merges into main. ASCII-only on purpose
# (Windows PowerShell 5.1 reads BOM-less scripts as ANSI).
#
# Usage:
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools\g4\run_g4_part2.ps1            # full run incl. push
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools\g4\run_g4_part2.ps1 -DryRun    # plan + read-only checks
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools\g4\run_g4_part2.ps1 -SkipPush # everything but push
param(
    [string]$RepoRoot = 'C:\Users\MHKun\Avlu',
    [string]$G4Root = "$env:TEMP\opencode\g4prep",
    [string]$HamDir = 'C:\Users\MHKun\Avlu ham',
    [string]$MegaKitZip = 'C:\Users\MHKun\Avlu ham\model\Stylized Nature MegaKit[Standard].zip',
    [string]$Branch = 'codex/avlu-g4-part2-megakit-crops',
    [string]$Git = 'C:\Program Files\Git\bin\git.exe',
    [switch]$DryRun,
    [switch]$SkipPush
)
$ErrorActionPreference = 'Stop'
$Utf8 = New-Object System.Text.UTF8Encoding($false)

function Log([string]$m) { Write-Host ("[g4part2] " + $m) }

function Assert-True($cond, [string]$msg) {
    if (-not $cond) { throw ("PRECONDITION FAILED: " + $msg) }
}

function Invoke-Step([string]$what, [scriptblock]$body) {
    if ($DryRun) { Log ("DRYRUN would: " + $what); return }
    Log ($what)
    & $body
}

function Copy-Tree([string]$src, [string]$dst, [string[]]$include = @('*'), [string[]]$exclude = @()) {
    if (-not (Test-Path -LiteralPath $dst)) { New-Item -ItemType Directory -Force -Path $dst | Out-Null }
    $args = @($src, $dst, '/E', '/NFL', '/NDL', '/NJH', '/NJS', '/NP')
    foreach ($m in $include) { $args += @('/IF', $m) }
    foreach ($x in $exclude) { $args += @('/XF', $x) }
    $null = & robocopy.exe @args
    if ($LASTEXITCODE -ge 8) { throw ("robocopy failed (" + $LASTEXITCODE + "): " + $src + " -> " + $dst) }
}

# ---------- paths ----------
$Prepared = Join-Path $G4Root 'out\prepared'
$Work = Join-Path $G4Root 'work'
$Extract = Join-Path $G4Root 'extract'
$BlenderPy = Join-Path $G4Root 'tools\blender-4.2.19-windows-x64\4.2\python\bin\python.exe'
$CropsStats = Join-Path $Work 'crops_stats.json'
$MegaStats = Join-Path $Work 'megakit_stats.json'
$ManifestOut = Join-Path $Work 'manifest_g4_part2.json'
$VerifyReportOut = Join-Path $Work 'verify_report_g4_part2.txt'
$ToolsG4 = Join-Path $RepoRoot 'tools\g4'
$ModelSources = Join-Path $RepoRoot 'model_sources'
$StagedPrepared = Join-Path $ModelSources 'prepared_g4'

Log ("Repo=" + $RepoRoot + " G4Root=" + $G4Root + " Branch=" + $Branch + " DryRun=" + $DryRun + " SkipPush=" + $SkipPush)

# ---------- phase 0: preflight ----------
Log 'Phase 0: preflight'
foreach ($p in @($RepoRoot, $G4Root, $Prepared, $Work, $Extract, $ToolsG4, $ModelSources, $HamDir, $MegaKitZip, $BlenderPy, $CropsStats, $MegaStats)) {
    Assert-True (Test-Path -LiteralPath $p) ("missing path: " + $p)
}
foreach ($s in @('export_crops.py', 'decimate_megakit.py', 'build_megakit.py', 'verify_prepared.py', 'analyze_color.py', 'resize_textures.ps1')) {
    Assert-True (Test-Path -LiteralPath (Join-Path $G4Root $s)) ("missing g4prep script: " + $s)
}
foreach ($s in @('normalize_prepared.py', 'build_manifest.py', 'README.md', 'model_sources_README.md', 'assets_section_part2.md', 'progress_section_part2.md')) {
    Assert-True (Test-Path -LiteralPath (Join-Path $ToolsG4 $s)) ("missing tools/g4 file: " + $s)
}
Assert-True (Test-Path -LiteralPath (Join-Path $Extract 'megakit\glTF')) 'missing extract/megakit/glTF'
Assert-True (Test-Path -LiteralPath (Join-Path $Extract 'farm_fbx_zip\FBX')) 'missing extract/farm_fbx_zip/FBX'
Assert-True (Test-Path -LiteralPath (Join-Path $HamDir 'model\License.txt')) 'missing ham license'
$hamLicense = [System.IO.File]::ReadAllText((Join-Path $HamDir 'model\License.txt'))
Assert-True ($hamLicense -match 'CC0') 'ham license is not CC0'

$null = & $Git -C $RepoRoot fetch origin --prune 2>&1
if ($LASTEXITCODE -ne 0) { throw 'git fetch failed' }
$head = (& $Git -C $RepoRoot rev-parse HEAD)
$originMain = (& $Git -C $RepoRoot rev-parse origin/main)
Assert-True ($head -eq $originMain) ("local HEAD (" + $head + ") differs from origin/main (" + $originMain + ")")
$statusLines = @(& $Git -C $RepoRoot status --porcelain=v1)
$trackedChanges = @($statusLines | Where-Object { $_ -notmatch '^\?\?' })
Assert-True ($trackedChanges.Count -eq 0) ("tracked files already modified: " + ($trackedChanges -join ' | '))
$unexpected = @($statusLines | Where-Object { $_ -match '^\?\?' -and $_ -notmatch '^\?\? (tools/|model_sources/)' })
Assert-True ($unexpected.Count -eq 0) ("unexpected untracked paths: " + ($unexpected -join ' | '))
$gitName = (& $Git -C $RepoRoot config user.name)
$gitMail = (& $Git -C $RepoRoot config user.email)
Assert-True ($gitName -and $gitMail) 'git identity (user.name/user.email) not configured'

$cropsRecords = [System.IO.File]::ReadAllText($CropsStats, $Utf8) | ConvertFrom-Json
$megaRecords = [System.IO.File]::ReadAllText($MegaStats, $Utf8) | ConvertFrom-Json
Assert-True (@($cropsRecords).Count -eq 102) ("crops stats records = " + @($cropsRecords).Count + ", expected 102")
Assert-True (@($megaRecords).Count -eq 68) ("megakit stats records = " + @($megaRecords).Count + ", expected 68")
$glbOnDisk = @(Get-ChildItem -LiteralPath $Prepared -Recurse -Filter *.glb)
Assert-True ($glbOnDisk.Count -eq 170) ("prepared GLB count = " + $glbOnDisk.Count + ", expected 170")
$texJobs = [System.IO.File]::ReadAllText((Join-Path $Work 'tex_jobs.json'), $Utf8) | ConvertFrom-Json
$missingTex = @($texJobs | Where-Object { -not (Test-Path -LiteralPath $_.out) })
Assert-True ($missingTex.Count -eq 0) ("missing resized texture outputs: " + $missingTex.Count)
Log ("Preflight OK: 102 crops stats, 68 megakit stats, 170 prepared GLBs, " + $texJobs.Count + " texture outputs.")

# ---------- phase 1: normalize + verify prepared tree ----------
Log 'Phase 1: normalize (COLOR_0 / single-node) then verify prepared GLBs'
if (-not $DryRun) {
    $out = & $BlenderPy (Join-Path $ToolsG4 'normalize_prepared.py') $Prepared 2>&1
    $out | ForEach-Object { $_ | Write-Host }
    if ($LASTEXITCODE -ne 0) { throw 'normalize_prepared.py failed' }
    $verify = & $BlenderPy (Join-Path $G4Root 'verify_prepared.py') $Prepared 2>&1
    $verify | ForEach-Object { $_ | Write-Host }
    [System.IO.File]::WriteAllText($VerifyReportOut, (($verify | Out-String)), $Utf8)
    if ($LASTEXITCODE -ne 0) { throw 'verify_prepared.py failed (see report above)' }
}
else { Log 'DRYRUN skipped normalize+verify (they write into %TEMP% only).' }

# ---------- phase 2: merged manifest ----------
Log 'Phase 2: build merged manifest and cross-check stats <-> prepared tree'
$summaryJson = $null
if (-not $DryRun) {
    $mScript = Join-Path $ToolsG4 'build_manifest.py'
    $mArgs = @($mScript, '--crops', $CropsStats, '--megakit', $MegaStats, '--prepared', $Prepared, '--out', $ManifestOut)
    $stdout = Join-Path $Work 'manifest_stdout.txt'
    $stderr = Join-Path $Work 'manifest_stderr.txt'
    $proc = Start-Process -FilePath $BlenderPy -ArgumentList $mArgs -NoNewWindow -Wait -PassThru -RedirectStandardOutput $stdout -RedirectStandardError $stderr
    $out = @()
    if (Test-Path -LiteralPath $stdout) { $out += [System.IO.File]::ReadAllLines($stdout) }
    if (Test-Path -LiteralPath $stderr) { $out += [System.IO.File]::ReadAllLines($stderr) }
    $out | ForEach-Object { $_ | Write-Host }
    if ($proc.ExitCode -ne 0) { throw 'build_manifest.py failed' }
    $line = @($out | Where-Object { $_ -match '^SUMMARY ' }) | Select-Object -First 1
    Assert-True ($null -ne $line) 'SUMMARY line not found'
    $summaryJson = ($line -replace '^SUMMARY ', '')
}
else {
    $bytes = ($glbOnDisk | Measure-Object Length -Sum).Sum
    $summaryJson = ('{"models": 170, "bytes": ' + $bytes + ', "crops": 102, "megakit": 68}')
}
$summary = $summaryJson | ConvertFrom-Json
Log ("Manifest summary: models=" + $summary.models + " bytes=" + $summary.bytes + " crops=" + $summary.crops + " megakit=" + $summary.megakit)

# ---------- phase 3: stage sources, prepared pack, scripts ----------
Log 'Phase 3: stage raw sources, prepared GLBs, manifest, report and scripts into the repo'
Invoke-Step 'stage prepared_g4 GLB tree' { Copy-Tree $Prepared $StagedPrepared @('*.glb') }
Invoke-Step 'copy manifest, verify report and stats payloads' {
    Copy-Item -LiteralPath $ManifestOut -Destination (Join-Path $StagedPrepared 'manifest.json') -Force
    Copy-Item -LiteralPath $VerifyReportOut -Destination (Join-Path $StagedPrepared 'VERIFY_REPORT.txt') -Force
    Copy-Item -LiteralPath $CropsStats -Destination (Join-Path $StagedPrepared 'crops_stats.json') -Force
    Copy-Item -LiteralPath $MegaStats -Destination (Join-Path $StagedPrepared 'megakit_stats.json') -Force
}
Invoke-Step 'stage MegaKit glTF source subset (no OBJ/FBX/normal maps)' {
    Copy-Tree (Join-Path $Extract 'megakit\glTF') (Join-Path $ModelSources 'Stylized_Nature_MegaKit\glTF') @('*.gltf', '*.bin', '*.png', '*.jpg') @('*_Normal.png')
}
Invoke-Step 'extract MegaKit license/preview from zip and assert CC0' {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($MegaKitZip)
    try {
        $dst = Join-Path $ModelSources 'Stylized_Nature_MegaKit'
        $rootEntries = @($zip.Entries | Where-Object { $_.FullName -notmatch '/' })
        $lic = $rootEntries | Where-Object { $_.FullName -imatch '^license(_standard)?\.txt$' } | Select-Object -First 1
        $prev = $rootEntries | Where-Object { $_.FullName -imatch '^preview(_1)?\.(png|jpg)$' } | Select-Object -First 1
        if ($null -eq $lic) { throw 'MegaKit root license entry not found' }
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($lic, (Join-Path $dst 'License.txt'), $true)
        if ($null -ne $prev) {
            $ext = '.jpg'
            if ($prev.FullName -imatch '\.png$') { $ext = '.png' }
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($prev, (Join-Path $dst ('Preview' + $ext)), $true)
        }
    }
    finally { $zip.Dispose() }
    $lic = Join-Path $ModelSources 'Stylized_Nature_MegaKit\License.txt'
    Assert-True (Test-Path -LiteralPath $lic) 'MegaKit License.txt not extracted'
    Assert-True ([System.IO.File]::ReadAllText($lic) -match 'CC0') 'MegaKit license is not CC0'
}
Invoke-Step 'stage Ultimate Crops FBX sources + license/preview' {
    Copy-Tree (Join-Path $Extract 'farm_fbx_zip\FBX') (Join-Path $ModelSources 'Ultimate_Crops\FBX') @('*.fbx')
    $dst = Join-Path $ModelSources 'Ultimate_Crops'
    Copy-Item -LiteralPath (Join-Path $HamDir 'model\License.txt') -Destination (Join-Path $dst 'License.txt') -Force
    $prev = Join-Path $HamDir 'model\Preview.png'
    if (Test-Path -LiteralPath $prev) { Copy-Item -LiteralPath $prev -Destination (Join-Path $dst 'Preview.png') -Force }
    $fbxCount = @(Get-ChildItem -LiteralPath (Join-Path $dst 'FBX') -Filter *.fbx)
    Assert-True ($fbxCount.Count -eq 102) ("staged FBX count = " + $fbxCount.Count + ", expected 102")
}
Invoke-Step 'preserve conversion scripts in tools/g4' {
    foreach ($s in @('export_crops.py', 'decimate_megakit.py', 'build_megakit.py', 'verify_prepared.py', 'analyze_color.py', 'resize_textures.ps1')) {
        Copy-Item -LiteralPath (Join-Path $G4Root $s) -Destination (Join-Path $ToolsG4 $s) -Force
    }
    Set-Content -LiteralPath (Join-Path $ToolsG4 '.gitignore') -Value @('blender-*.zip', 'work/', '*.bin.tmp') -Encoding ASCII
}
Invoke-Step 'refresh model_sources/README.md' {
    Copy-Item -LiteralPath (Join-Path $ToolsG4 'model_sources_README.md') -Destination (Join-Path $ModelSources 'README.md') -Force
}
Invoke-Step 'extend model_sources/.gitignore with part-2 exclusions' {
    $gi = Join-Path $ModelSources '.gitignore'
    $text = [System.IO.File]::ReadAllText($gi, $Utf8)
    if ($text -notmatch 'g4-part2') {
        $text = $text.TrimEnd() + "`r`n`r`n# g4-part2: keep redundant raw copies and archives out of Git history.`r`nStylized_Nature_MegaKit/OBJ/`r`nStylized_Nature_MegaKit/FBX*/`r`nUltimate_Crops/Blends/`r`n*.zip`r`n"
        [System.IO.File]::WriteAllText($gi, $text, $Utf8)
    }
}

# ---------- phase 4: docs ----------
Log 'Phase 4: append inventory and progress records'
Invoke-Step 'append AVLU_ASSETS.md section 7' {
    $path = Join-Path $RepoRoot 'AVLU_ASSETS.md'
    $text = [System.IO.File]::ReadAllText($path, $Utf8)
    if ($text -notmatch '## 7\. G4 Part 2') {
        $tpl = [System.IO.File]::ReadAllText((Join-Path $ToolsG4 'assets_section_part2.md'), $Utf8)
        $tpl = $tpl.Replace('{{MODELS}}', [string]$summary.models).Replace('{{CROPS}}', [string]$summary.crops).Replace('{{MEGAKIT}}', [string]$summary.megakit).Replace('{{BYTES}}', [string]$summary.bytes)
        [System.IO.File]::WriteAllText($path, $text.TrimEnd() + "`r`n" + $tpl, $Utf8)
    }
}
Invoke-Step 'append AVLU_PROGRESS.md section 12' {
    $path = Join-Path $RepoRoot 'AVLU_PROGRESS.md'
    $text = [System.IO.File]::ReadAllText($path, $Utf8)
    if ($text -notmatch '## 12\. G4 Part 2') {
        $tpl = [System.IO.File]::ReadAllText((Join-Path $ToolsG4 'progress_section_part2.md'), $Utf8)
        $tpl = $tpl.Replace('{{MODELS}}', [string]$summary.models).Replace('{{CROPS}}', [string]$summary.crops).Replace('{{MEGAKIT}}', [string]$summary.megakit).Replace('{{BYTES}}', [string]$summary.bytes).Replace('{{BRANCH}}', $Branch)
        [System.IO.File]::WriteAllText($path, $text.TrimEnd() + "`r`n" + $tpl, $Utf8)
    }
}

# ---------- phase 5: branch, commit, push ----------
Log 'Phase 5: create branch, commit staged delivery, push'
if ($DryRun) {
    Log ("DRYRUN would: git switch -c " + $Branch + "; add model_sources tools/g4 AVLU_ASSETS.md AVLU_PROGRESS.md; commit; push -u origin " + $Branch)
}
else {
    $existing = & $Git -C $RepoRoot branch --list $Branch
    if ($existing) { $Branch = $Branch + '-' + (Get-Date -Format 'yyyyMMddHHmmss') }
    & $Git -C $RepoRoot switch -c $Branch
    if ($LASTEXITCODE -ne 0) { throw 'git switch -c failed' }
    & $Git -C $RepoRoot add -- model_sources tools/g4 AVLU_ASSETS.md AVLU_PROGRESS.md
    if ($LASTEXITCODE -ne 0) { throw 'git add failed' }
    & $Git -C $RepoRoot commit -m 'assets(g4): complete MegaKit + Ultimate Crops prepared model pipeline (part 2)' -m 'Verified 170 prepared GLBs, merged manifest, staged raw glTF/FBX sources with CC0 licenses, preserved conversion scripts in tools/g4, updated inventory and progress records. Game code untouched; catalog integration is left to AI Studio.'
    if ($LASTEXITCODE -ne 0) { throw 'git commit failed' }
    if (-not $SkipPush) {
        & $Git -C $RepoRoot push -u origin $Branch
        if ($LASTEXITCODE -ne 0) { throw 'git push failed (branch commit remains local)' }
        Log ("Pushed branch " + $Branch + ". Compare: https://github.com/mhkuntug/Avlu/compare/main..." + $Branch)
    }
    else { Log ("Local branch " + $Branch + " committed; push skipped by -SkipPush.") }
}

Log ("DONE. models=" + $summary.models + " bytes=" + $summary.bytes + " branch=" + $Branch + " main untouched.")
