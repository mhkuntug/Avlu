# Avlu new packs (31.12.2026) - extract the 12 newly downloaded asset packs into the prep workspace.
# ASCII only; run with Windows PowerShell 5.1.
# Raw archives stay OUT of the repository (convention from prepared_g4/prepared_g5_g7):
# this script only unpacks them under a %TEMP% workspace for inspection/preparation.
param(
    [Parameter(Mandatory = $true)][string]$SourceRoot,
    [Parameter(Mandatory = $true)][string]$Workspace
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$extract = Join-Path $Workspace 'extract'
New-Item -ItemType Directory -Force -Path $extract | Out-Null

function Expand-Zip([string]$zip, [string]$dst) {
    New-Item -ItemType Directory -Force -Path $dst | Out-Null
    $z = [System.IO.Compression.ZipFile]::OpenRead($zip)
    try {
        foreach ($e in $z.Entries) {
            $t = Join-Path $dst $e.FullName
            $d = Split-Path -Parent $t
            if (-not (Test-Path -LiteralPath $d)) { New-Item -ItemType Directory -Force -Path $d | Out-Null }
            if ($e.Name -ne '') { [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $t, $true) }
        }
    } finally { $z.Dispose() }
    return (Get-ChildItem $dst -Recurse -File).Count
}

# Folder packs (Quaternius-style: Blend/FBX/Buildings/Props zips + License.txt)
$packs = @(
    @{ dir = 'Farm Buildings Pack';                key = 'farm_buildings';           zips = @(
        @{ z = 'Blend-20261230T105009Z-1-001.zip';  sub = 'blends' },
        @{ z = 'FBX-20261230T105007Z-1-001.zip';   sub = 'fbx' }) },
    @{ dir = 'Furniture Pack';                     key = 'furniture';                zips = @(
        @{ z = 'Blends-20261230T114516Z-1-001.zip'; sub = 'blends' },
        @{ z = 'FBX-20261230T114513Z-1-001.zip';    sub = 'fbx' }) },
    @{ dir = 'Medieval Village Pack December 2020'; key = 'medieval_village';       zips = @(
        @{ z = 'Buildings-20261230T104830Z-1-001.zip'; sub = 'buildings' },
        @{ z = 'Props-20261230T104833Z-1-001.zip';     sub = 'props' }) },
    @{ dir = 'Ultimate Food Pack';                 key = 'ultimate_food';            zips = @(
        @{ z = 'Blends-20261230T114009Z-1-001.zip'; sub = 'blends' },
        @{ z = 'FBX-20261230T114009Z-1-001.zip';    sub = 'fbx' }) },
    @{ dir = 'Ultimate Furniture Pack';            key = 'ultimate_furniture';       zips = @(
        @{ z = 'Blends-20261230T114408Z-1-001.zip'; sub = 'blends' },
        @{ z = 'FBX-20261230T114407Z-1-001.zip';    sub = 'fbx' }) },
    @{ dir = 'Ultimate House Interior Pack';       key = 'ultimate_house_interior';  zips = @(
        @{ z = 'Blends-20261230T114302Z-1-001.zip'; sub = 'blends' },
        @{ z = 'FBX-20261230T114300Z-1-001.zip';    sub = 'fbx' }) }
)

foreach ($p in $packs) {
    foreach ($z in $p.zips) {
        $zipPath = Join-Path $SourceRoot (Join-Path $p.dir $z.z)
        if (-not (Test-Path -LiteralPath $zipPath)) { throw ('missing zip: ' + $zipPath) }
        $dst = Join-Path $extract (Join-Path $p.key $z.sub)
        $n = Expand-Zip $zipPath $dst
        Write-Output ('EXTRACTED ' + $p.key + '/' + $z.sub + ' files=' + $n)
    }
    $lic = Join-Path $SourceRoot (Join-Path $p.dir 'License.txt')
    if (Test-Path -LiteralPath $lic) {
        Copy-Item -LiteralPath $lic -Destination (Join-Path $extract ($p.key + '_License.txt'))
        Write-Output ('LICENSE ' + $p.key)
    } else {
        Write-Output ('WARNING no License.txt in source folder: ' + $p.dir)
    }
}

# Loose zips (Sketchfab-style bulk GLB downloads + itch/Kenney kits)
$loose = @(
    @{ z = 'Cooking Assets-glb.zip';                 key = 'cooking_assets' },
    @{ z = 'Fantasy Props MegaKit[Standard].zip';    key = 'fantasy_props_megakit' },
    @{ z = 'kenney_food-kit.zip';                    key = 'kenney_food_kit' },
    @{ z = 'Low Poly Outdoor Decorations-glb.zip';   key = 'outdoor_decorations' },
    @{ z = 'Survival Kit-glb.zip';                   key = 'survival_kit' },
    @{ z = 'Survival Pack-glb.zip';                  key = 'survival_pack' }
)
foreach ($l in $loose) {
    $zipPath = Join-Path $SourceRoot $l.z
    if (-not (Test-Path -LiteralPath $zipPath)) { throw ('missing zip: ' + $zipPath) }
    $dst = Join-Path $extract $l.key
    $n = Expand-Zip $zipPath $dst
    Write-Output ('EXTRACTED ' + $l.key + ' files=' + $n)
}

Write-Output ('DONE extract root: ' + $extract)
