# Resizes/encodes baseColor textures for Avlu new-pack prepared GLBs (Windows PowerShell 5.1, GDI+).
# Same helper as tools/g5g7/resize_textures.ps1 (kept local so tools/newpacks is self-contained).
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File resize_textures.ps1 -JobsFile jobs.json
# jobs.json: [{ "src": "path/in.png", "out": "path/out", "maxPx": 512, "format": "jpg"|"png", "quality": 85 }]
param(
    [Parameter(Mandatory = $true)][string]$JobsFile
)
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

function Resize-EncodeImage {
    param([string]$Path, [int]$MaxPx, [string]$Format, [int]$Quality = 85)
    $src = [System.Drawing.Image]::FromFile($Path)
    try {
        $w = $src.Width; $h = $src.Height
        $scale = [Math]::Min(1.0, $MaxPx / [double][Math]::Max($w, $h))
        $nw = [Math]::Max(1, [int][Math]::Round($w * $scale))
        $nh = [Math]::Max(1, [int][Math]::Round($h * $scale))
        $pf = if ($Format -eq "png") { [System.Drawing.Imaging.PixelFormat]::Format32bppArgb } else { [System.Drawing.Imaging.PixelFormat]::Format24bppRgb }
        $dst = New-Object System.Drawing.Bitmap $nw, $nh, $pf
        try {
            $g = [System.Drawing.Graphics]::FromImage($dst)
            try {
                $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
                $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
                $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
                $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
                $attrs = New-Object System.Drawing.Imaging.ImageAttributes
                try {
                    $attrs.SetWrapMode([System.Drawing.Drawing2D.WrapMode]::TileFlipXY)
                    $destRect = New-Object System.Drawing.Rectangle 0, 0, $nw, $nh
                    $g.DrawImage($src, $destRect, 0, 0, $w, $h, [System.Drawing.GraphicsUnit]::Pixel, $attrs)
                } finally { $attrs.Dispose() }
            } finally { $g.Dispose() }
            $ms = New-Object System.IO.MemoryStream
            try {
                if ($Format -eq "png") {
                    $dst.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
                } else {
                    $enc = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq "image/jpeg" }
                    $ep = New-Object System.Drawing.Imaging.EncoderParameters 1
                    $ep.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality), ([long]$Quality)
                    $dst.Save($ms, $enc, $ep)
                }
                return ,$ms.ToArray()
            } finally { $ms.Dispose() }
        } finally { $dst.Dispose() }
    } finally { $src.Dispose() }
}

$jobs = Get-Content -LiteralPath $JobsFile -Raw -Encoding UTF8 | ConvertFrom-Json
foreach ($job in @($jobs)) {
    $outDir = Split-Path -Parent $job.out
    if ($outDir -and -not (Test-Path -LiteralPath $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }
    $q = if ($job.PSObject.Properties['quality'] -and $job.quality) { [int]$job.quality } else { 85 }
    $bytes = Resize-EncodeImage -Path $job.src -MaxPx ([int]$job.maxPx) -Format $job.format -Quality $q
    [System.IO.File]::WriteAllBytes($job.out, $bytes)
    Write-Output ("RESIZED {0} -> {1} ({2} B, maxPx={3}, {4})" -f (Split-Path -Leaf $job.src), (Split-Path -Leaf $job.out), $bytes.Length, $job.maxPx, $job.format)
}
