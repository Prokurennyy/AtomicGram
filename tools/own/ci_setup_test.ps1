# Installs AtomicGram on a clean Windows, starts it and updates it over the
# running program with the same arguments as extera_update.cpp.
param([string]$Setup)
$ErrorActionPreference = 'Stop'
$dir = Join-Path $env:APPDATA 'AtomicGram'
$exe = Join-Path $dir 'AtomicGram.exe'

function Fail([string]$Why) {
	Get-ChildItem setup*.log -ErrorAction SilentlyContinue | ForEach-Object { Get-Content $_ -Tail 60 }
	Get-ChildItem $dir -ErrorAction SilentlyContinue | Format-Table Name, Length
	Get-Content (Join-Path $dir 'log.txt') -Tail 40 -ErrorAction SilentlyContinue
	Write-Host "::error::$Why"
	exit 1
}
function Install([string[]]$Arguments) {
	$p = Start-Process -FilePath $Setup -ArgumentList $Arguments -PassThru
	if (-not $p.WaitForExit(300000)) { Fail 'the installer hangs' }
	if ($p.ExitCode -ne 0) { Fail "the installer returned $($p.ExitCode)" }
}
function Running { Get-Process AtomicGram -ErrorAction SilentlyContinue | Where-Object Path -eq $exe }
function WaitRunning([string]$Why) {
	for ($i = 0; $i -lt 60; $i++) {
		if (Running) { Start-Sleep 15; if (Running) { return }; Fail "$Why, then it closed" }
		Start-Sleep 1
	}
	Fail $Why
}

Install '/VERYSILENT', '/SUPPRESSMSGBOXES', '/NORESTART', '/LOG=setup1.log'
foreach ($file in 'AtomicGram.exe', 'unins000.exe', 'LICENSE.txt', 'python\python312.dll', 'modules\x64\d3d\d3dcompiler_47.dll') {
	if (-not (Test-Path (Join-Path $dir $file))) { Fail "not installed: $file" }
}
if (-not (Running)) { Start-Process $exe }
WaitRunning 'the installed program did not start'
$first = (Running | Select-Object -First 1).Id
Write-Host "ok    installed and started, process $first"

Set-Content (Join-Path $dir 'tdata\own_test') 'keep'
Install '/SILENT', '/SUPPRESSMSGBOXES', '/NORESTART', '/CLOSEAPPLICATIONS', '/RESTARTAPPLICATIONS', "/DIR=`"$dir`"", '/LOG=setup2.log'
WaitRunning 'the program did not come back after the update'
$second = @(Running)
if ($second.Id -contains $first) { Fail 'the old program is still running' }
if ($second.Count -ne 1) { Fail "$($second.Count) copies are running" }
if ((Get-Content (Join-Path $dir 'tdata\own_test')) -ne 'keep') { Fail 'the update lost user data' }
Write-Host "ok    updated over the running program, process $($second.Id), data is kept"

try {
	Add-Type -AssemblyName System.Windows.Forms, System.Drawing
	$screen = [System.Windows.Forms.Screen]::PrimaryScreen.Bounds
	$full = New-Object System.Drawing.Bitmap $screen.Width, $screen.Height
	[System.Drawing.Graphics]::FromImage($full).CopyFromScreen(0, 0, 0, 0, $full.Size)
	$stream = New-Object System.IO.MemoryStream
	$full.Save($stream, [System.Drawing.Imaging.ImageFormat]::Jpeg)
	Write-Host "SHOT $([Convert]::ToBase64String($stream.ToArray()))"
} catch { Write-Host "no screenshot: $_" }

Running | Stop-Process -Force
Start-Process (Join-Path $dir 'unins000.exe') -ArgumentList '/VERYSILENT', '/SUPPRESSMSGBOXES' -Wait
for ($i = 0; $i -lt 60 -and (Test-Path $exe); $i++) { Start-Sleep 1 }
if (Test-Path $exe) { Fail 'the uninstaller left the program' }
Write-Host 'ok    uninstalled'
exit 0
