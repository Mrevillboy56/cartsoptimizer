Add-Type -AssemblyName System.Drawing
[System.Threading.Thread]::CurrentThread.CurrentCulture = [System.Globalization.CultureInfo]::InvariantCulture

$outRoot = 'C:\Users\nasri\Desktop\mod deplemet project'
$S = 1024
$script:s  = 132.0      # pixels per world unit
$script:ox = 512.0
$script:oy = 470.0

$bmp = New-Object System.Drawing.Bitmap($S, $S, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$g.Clear([System.Drawing.Color]::Transparent)

function RoundedPath([float]$x,[float]$y,[float]$w,[float]$h,[float]$r){
  $p = New-Object System.Drawing.Drawing2D.GraphicsPath
  $d = $r*2
  $p.AddArc($x,$y,$d,$d,180,90); $p.AddArc($x+$w-$d,$y,$d,$d,270,90)
  $p.AddArc($x+$w-$d,$y+$h-$d,$d,$d,0,90); $p.AddArc($x,$y+$h-$d,$d,$d,90,90)
  $p.CloseFigure(); return $p
}
function P([double]$x,[double]$y,[double]$z){
  $px = $script:ox + ($x - $z)*0.8660254*$script:s
  $py = $script:oy + ($x + $z)*0.5*$script:s - $y*$script:s
  return @($px,$py)
}
function FaceXYZ($arr,$c1,$c2,$outline){
  $n = $arr.Count/3
  $pts = New-Object System.Drawing.PointF[] $n
  $miny = 1e9; $maxy = -1e9
  for($i=0;$i -lt $n;$i++){
    $p = P $arr[$i*3] $arr[$i*3+1] $arr[$i*3+2]
    $pts[$i] = New-Object System.Drawing.PointF ([float]$p[0]),([float]$p[1])
    if($p[1] -lt $miny){$miny=$p[1]}; if($p[1] -gt $maxy){$maxy=$p[1]}
  }
  if($maxy-$miny -lt 0.5){ $maxy = $miny+0.6 }
  $br = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
    (New-Object System.Drawing.PointF 0,([float]$miny)),
    (New-Object System.Drawing.PointF 0,([float]$maxy)),$c1,$c2)
  $g.FillPolygon($br,$pts)
  if($outline){ $g.DrawPolygon((New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(38,10,14,22),2)),$pts) }
}
function Box($cx,$cz,$y0,$w,$h,$d,$t1,$t2,$r1,$r2,$l1,$l2){
  $x0=$cx-$w/2; $x1=$cx+$w/2; $z0=$cz-$d/2; $z1=$cz+$d/2; $y1=$y0+$h
  # right (+x)
  FaceXYZ @($x1,$y1,$z0, $x1,$y1,$z1, $x1,$y0,$z1, $x1,$y0,$z0) $r1 $r2 $true
  # left (+z)
  FaceXYZ @($x0,$y1,$z1, $x1,$y1,$z1, $x1,$y0,$z1, $x0,$y0,$z1) $l1 $l2 $true
  # top
  FaceXYZ @($x0,$y1,$z0, $x1,$y1,$z0, $x1,$y1,$z1, $x0,$y1,$z1) $t1 $t2 $true
}

function C([int]$a,[int]$r,[int]$gg,[int]$b){ return [System.Drawing.Color]::FromArgb($a,$r,$gg,$b) }

# ---------- background ----------
$bg = RoundedPath 12 12 ($S-24) ($S-24) 200
$bgB = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
  (New-Object System.Drawing.PointF 200,0),(New-Object System.Drawing.PointF 820,$S),
  (C 255 155 227 255),(C 255 44 176 239))
$g.FillPath($bgB,$bg)
# soft bright glow behind object (matches reference's luminous cyan)
$glow = New-Object System.Drawing.Drawing2D.GraphicsPath
$glow.AddEllipse(210,150,600,600)
$gp = New-Object System.Drawing.Drawing2D.PathGradientBrush($glow)
$gp.CenterColor = (C 120 235 255 255)
$gp.SurroundColors = @((C 0 120 210 245))
$g.FillPath($gp,$glow)
$g.DrawPath((New-Object System.Drawing.Pen (C 60 255 255 255),3),$bg)

# ---------- ground shadow ----------
$sh = New-Object System.Drawing.Drawing2D.GraphicsPath
$sh.AddEllipse(250,600,540,210)
$shb = New-Object System.Drawing.Drawing2D.PathGradientBrush($sh)
$shb.CenterColor = (C 70 20 60 90); $shb.SurroundColors=@((C 0 20 60 90))
$g.FillPath($shb,$sh)

# ---------- rails ----------
Box 0 0 -0.14 4.6 0.14 2.7 (C 255 168 122 74) (C 255 140 96 54) (C 255 118 78 40) (C 255 96 62 30) (C 255 104 68 34) (C 255 84 54 26)
# two steel rails
Box 0 -0.72 0.0 4.5 0.09 0.22 (C 255 214 219 227) (C 255 190 196 206) (C 255 172 178 190) (C 255 150 156 170) (C 255 158 164 178) (C 255 138 144 158)
Box 0  0.72 0.0 4.5 0.09 0.22 (C 255 214 219 227) (C 255 190 196 206) (C 255 172 178 190) (C 255 150 156 170) (C 255 158 164 178) (C 255 138 144 158)

# ---------- minecart body ----------
$cartW=1.7; $cartD=1.7; $cartH=0.95
Box 0 0 0.0 $cartW $cartH $cartD `
  (C 255 205 212 222) (C 255 188 195 206) `
  (C 255 165 173 186) (C 255 150 158 172) `
  (C 255 137 146 161) (C 255 120 129 145)
# inner cavity (open bucket)
FaceXYZ @(-0.62,0.9,-0.62, 0.62,0.9,-0.62, 0.62,0.9,0.62, -0.62,0.9,0.62) (C 255 70 78 92) (C 255 54 60 72) $false
FaceXYZ @(-0.62,0.9,0.62, 0.62,0.9,0.62, 0.62,0.55,0.62, -0.62,0.55,0.62) (C 255 58 64 78) (C 255 44 50 62) $false
FaceXYZ @(0.62,0.9,-0.62, 0.62,0.9,0.62, 0.62,0.55,0.62, 0.62,0.55,-0.62) (C 255 66 72 86) (C 255 50 56 68) $false

# ---------- TNT block ----------
$tBase=0.6; $tW=1.02; $tD=1.02; $tH=0.82
Box 0 0 $tBase $tW $tH $tD `
  (C 255 236 74 48) (C 255 214 58 36) `
  (C 255 200 52 32) (C 255 176 40 24) `
  (C 255 168 38 22) (C 255 146 30 16)
# white band wrapping the lower band of the block (right + left faces)
$by0=$tBase+0.16; $by1=$tBase+0.34
$x0t=-$tW/2; $x1t=$tW/2; $z0t=-$tD/2; $z1t=$tD/2
FaceXYZ @($x1t,$by1,$z0t, $x1t,$by1,$z1t, $x1t,$by0,$z1t, $x1t,$by0,$z0t) (C 255 244 246 248) (C 255 232 234 238) $false
FaceXYZ @($x0t,$by1,$z1t, $x1t,$by1,$z1t, $x1t,$by0,$z1t, $x0t,$by0,$z1t) (C 255 236 238 242) (C 255 220 223 228) $false
FaceXYZ @($x0t,$by1,$z0t, $x1t,$by1,$z0t, $x1t,$by0,$z0t, $x0t,$by0,$z0t) (C 255 238 240 244) (C 255 224 226 231) $false

# ---------- "TNT" on the top face via affine map ----------
$topY = $tBase+$tH
$p0 = P $x0t $topY $z0t      # back
$p1 = P $x1t $topY $z0t      # right
$p2 = P $x0t $topY $z1t      # left
$Wsrc=200.0; $Hsrc=150.0
$a=($p1[0]-$p0[0])/$Wsrc; $b=($p1[1]-$p0[1])/$Wsrc
$cc=($p2[0]-$p0[0])/$Hsrc; $d2=($p2[1]-$p0[1])/$Hsrc
$M = New-Object System.Drawing.Drawing2D.Matrix($a,$b,$cc,$d2,$p0[0],$p0[1])
$g.Transform = $M
$fnt = New-Object System.Drawing.Font('Arial Black',64,[System.Drawing.FontStyle]::Bold,[System.Drawing.GraphicsUnit]::Pixel)
$sf = New-Object System.Drawing.StringFormat; $sf.Alignment=[System.Drawing.StringAlignment]::Center; $sf.LineAlignment=[System.Drawing.StringAlignment]::Center
$g.DrawString('TNT',$fnt,(New-Object System.Drawing.SolidBrush (C 255 26 26 30)),(New-Object System.Drawing.RectangleF 0,0,$Wsrc,($Hsrc*0.9)),$sf)
$g.ResetTransform()

# ---------- fuse + spark on top ----------
$sparkC = P 0.18 ($topY+0.02) -0.2
$g.FillEllipse((New-Object System.Drawing.SolidBrush (C 255 255 236 150)),($sparkC[0]-14),($sparkC[1]-14),28,28)
$g.FillEllipse((New-Object System.Drawing.SolidBrush (C 255 255 150 40)),($sparkC[0]-7),($sparkC[1]-7),14,14)

$g.Dispose()

# ---------- export ----------
$assetDir = Join-Path $outRoot 'src\main\resources\assets\cartsoptimizer'
if (-not (Test-Path $assetDir)) { New-Item -ItemType Directory -Path $assetDir -Force | Out-Null }
function Save-Size($src,$path,$px){
  $dst = New-Object System.Drawing.Bitmap $px,$px
  $gg = [System.Drawing.Graphics]::FromImage($dst)
  $gg.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
  $gg.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
  $gg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
  $gg.DrawImage($src,0,0,$px,$px)
  $dst.Save($path,[System.Drawing.Imaging.ImageFormat]::Png); $gg.Dispose(); $dst.Dispose()
}
$bmp.Save((Join-Path $outRoot 'icon_1024.png'),[System.Drawing.Imaging.ImageFormat]::Png)
Save-Size $bmp (Join-Path $outRoot 'icon_256.png') 256
Save-Size $bmp (Join-Path $assetDir 'icon.png') 128
$bmp.Dispose()
"ICON_OK"
Get-ChildItem $assetDir -Filter icon.png | ForEach-Object { "asset: " + $_.Length + " bytes" }
Get-ChildItem $outRoot -Filter 'icon_*.png' | ForEach-Object { "master: " + $_.Name + " " + $_.Length + " bytes" }
