# Avlu G5-G7 - extract character/animation/animal source packs into the prep workspace.
# ASCII only; run with PowerShell 5.1.
param(
    [Parameter(Mandatory = $true)][string]$SourceRoot,
    [Parameter(Mandatory = $true)][string]$Workspace
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$extract = Join-Path $Workspace 'extract'
$targets = @(
    @{ zip = (Join-Path $SourceRoot 'Universal Base Characters[Standard].zip');            dst = (Join-Path $extract 'base_characters');   want = 112 },
    @{ zip = (Join-Path $SourceRoot 'Modular Character Outfits - Fantasy[Standard].zip'); dst = (Join-Path $extract 'outfits_fantasy');    want = 195 },
    @{ zip = (Join-Path $SourceRoot 'Universal Animation Library[Standard].zip');        dst = (Join-Path $extract 'anim_lib_1');        want = 9 },
    @{ zip = (Join-Path $SourceRoot 'Universal Animation Library 2[Standard].zip');       dst = (Join-Path $extract 'anim_lib_2');        want = 13 },
    @{ zip = (Join-Path $SourceRoot 'farm animal pack\Blends-20261229T095318Z-1-001.zip'); dst = (Join-Path $extract 'farm_animals\blends'); want = 7 },
    @{ zip = (Join-Path $SourceRoot 'FBX-20261229T095314Z-1-001.zip');                    dst = (Join-Path $extract 'farm_animals\fbx');  want = 7 },
    @{ zip = (Join-Path $SourceRoot 'Ultimate Animated Animal Pack\glTF-20261229T095700Z-1-001.zip'); dst = (Join-Path $extract 'animated_animals\gltf'); want = 12 },
    @{ zip = (Join-Path $SourceRoot 'Ultimate Animated Animal Pack\Blends-20261229T095704Z-1-001.zip'); dst = (Join-Path $extract 'animated_animals\blends'); want = 12 }
)

foreach ($t in $targets) {
    if (Test-Path -LiteralPath $t.dst) { Remove-Item -LiteralPath $t.dst -Recurse -Force }
    New-Item -ItemType Directory -Force -Path $t.dst | Out-Null
    $zip = [System.IO.Compression.ZipFile]::OpenRead($t.zip)
    try {
        foreach ($e in $zip.Entries) {
            if (-not $e.Name) { continue }
            $rel = $e.FullName
            $slash = $rel.IndexOf('/')
            if ($slash -ge 0) { $rel = $rel.Substring($slash + 1) }
            $dest = Join-Path $t.dst ($rel -replace '/', '\')
            $parent = Split-Path $dest -Parent
            if (-not (Test-Path -LiteralPath $parent)) { New-Item -ItemType Directory -Force -Path $parent | Out-Null }
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $dest, $true)
        }
    }
    finally { $zip.Dispose() }
    $count = @(Get-ChildItem -LiteralPath $t.dst -Recurse -File).Count
    Write-Output ('EXTRACTED ' + (Split-Path -Leaf $t.zip) + ' files=' + $count + ' want=' + $t.want)
    if ($count -lt $t.want) { throw ('extraction short: ' + (Split-Path -Leaf $t.zip)) }
}

$licenses = Join-Path $Workspace 'licenses'
New-Item -ItemType Directory -Force -Path $licenses | Out-Null
Copy-Item -LiteralPath (Join-Path $SourceRoot 'farm animal pack\License.txt') -Destination (Join-Path $licenses 'farm_animals_License.txt') -Force
Copy-Item -LiteralPath (Join-Path $SourceRoot 'Ultimate Animated Animal Pack\License.txt') -Destination (Join-Path $licenses 'animated_animals_License.txt') -Force
$licensePairs = @(
    @{ zip = 'Universal Base Characters[Standard].zip';            out = 'base_characters_License.txt' },
    @{ zip = 'Modular Character Outfits - Fantasy[Standard].zip'; out = 'outfits_License.txt' },
    @{ zip = 'Universal Animation Library[Standard].zip';         out = 'anim_lib_1_License.txt' },
    @{ zip = 'Universal Animation Library 2[Standard].zip';       out = 'anim_lib_2_License.txt' }
)
foreach ($p in $licensePairs) {
    $zip = [System.IO.Compression.ZipFile]::OpenRead((Join-Path $SourceRoot $p.zip))
    try {
        $entry = $zip.Entries | Where-Object { $_.Name -imatch '^license' } | Select-Object -First 1
        if ($null -eq $entry) { throw ('license missing: ' + $p.zip) }
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, (Join-Path $licenses $p.out), $true)
    }
    finally { $zip.Dispose() }
}
Write-Output '--- licenses ---'
Get-ChildItem -LiteralPath $licenses | ForEach-Object {
    Write-Output ($_.Name + ' | ' + $_.Length + ' | CC0=' + ([string]([System.IO.File]::ReadAllText($_.FullName)).Contains('CC0')))
}
Write-Output '--- anim library READMEs ---'
foreach ($f in @(
    (Join-Path $extract 'anim_lib_1\Universal Animation Library[Standard]\README.txt'),
    (Join-Path $extract 'anim_lib_2\Universal Animation Library 2[Standard]\README.txt')
)) {
    Write-Output ('== ' + (Split-Path -Leaf $f))
    if (Test-Path -LiteralPath $f) { Get-Content -LiteralPath $f | Select-Object -First 25 } else { Write-Output 'missing' }
}
