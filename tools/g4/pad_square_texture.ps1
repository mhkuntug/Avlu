# Avlu G4 Part 2 - pad a resized cutout texture to a square POT canvas (keeps pixels,
# adds transparent border rows/columns). Windows PowerShell 5.1 + GDI+, ASCII only.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File pad_square_texture.ps1 -Path <png>
param(
    [Parameter(Mandatory = $true)][string]$Path
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

# Read pixels through a memory copy so no file handle stays open while we overwrite.
$bytes = [System.IO.File]::ReadAllBytes($Path)
$msIn = New-Object System.IO.MemoryStream (,$bytes)
$src = [System.Drawing.Image]::FromStream($msIn)
try {
    $w = $src.Width
    $h = $src.Height
    $size = [Math]::Max($w, $h)

    $dst = New-Object System.Drawing.Bitmap $size, $size, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = $null
    try {
        $g = [System.Drawing.Graphics]::FromImage($dst)
        $g.Clear([System.Drawing.Color]::FromArgb(0, 0, 0, 0))
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $rect = New-Object System.Drawing.Rectangle 0, 0, $w, $h
        $g.DrawImage($src, $rect, 0, 0, $w, $h, [System.Drawing.GraphicsUnit]::Pixel)
    }
    finally {
        if ($g) { $g.Dispose() }
    }

    $tmp = $Path + '.padsquare.tmp'
    try {
        $dst.Save($tmp, [System.Drawing.Imaging.ImageFormat]::Png)
    }
    finally {
        $dst.Dispose()
    }
}
finally {
    $src.Dispose()
    $msIn.Dispose()
}
Move-Item -LiteralPath ($Path + '.padsquare.tmp') -Destination $Path -Force
Write-Output ("PADDED " + (Split-Path -Leaf $Path) + " -> square canvas")
