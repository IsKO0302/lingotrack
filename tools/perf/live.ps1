# live.ps1: drives the real LingoTrack window through UI Automation, without the mouse of the user
param([string]$Folder, [string]$Shots, [string]$Step, [string]$Exe = '')
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes, System.Drawing
if (-not ('Win' -as [type])) {
Add-Type -ReferencedAssemblies System.Drawing.Common, System.Drawing.Primitives, System.Private.Windows.GdiPlus, System.Private.Windows.Core -TypeDefinition @'
using System; using System.Drawing; using System.Runtime.InteropServices;
public static class Win {
  [StructLayout(LayoutKind.Sequential)] public struct Rect { public int L, T, R, B; }
  [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out Rect r);
  [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h, IntPtr dc, uint flags);
  [DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
}
'@
}
[void][Win]::SetProcessDPIAware()
$AE = [System.Windows.Automation.AutomationElement]
$TS = [System.Windows.Automation.TreeScope]
function Get-LingoWindow([int]$seconds = 30) {
    $until = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $until) {
        $p = Get-Process javaw, java, LingoTrack -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -like 'LingoTrack*' } | Select-Object -First 1
        if ($p) { return $p }
        Start-Sleep -Milliseconds 200
    }
    throw 'No LingoTrack window'
}
function Find-Named($root, [string]$name, [int]$seconds = 15) {
    $c = New-Object System.Windows.Automation.PropertyCondition($AE::NameProperty, $name)
    $until = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $until) {
        foreach ($e in $root.FindAll($TS::Descendants, $c)) { if ($e.Current.IsEnabled) { return $e } }
        Start-Sleep -Milliseconds 250
    }
    throw "Not on the screen: $name"
}
function Invoke-Named($root, [string]$name) {
    [void](Find-Named $root $name)
    $c = New-Object System.Windows.Automation.PropertyCondition($AE::NameProperty, $name); $x = $null
    $e = $root.FindAll($TS::Descendants, $c) | Where-Object { $_.Current.IsEnabled -and $_.TryGetCurrentPattern([System.Windows.Automation.InvokePattern]::Pattern, [ref]$x) } | Select-Object -First 1
    if (-not $e) { throw "Nothing to press: $name" }
    $e.GetCurrentPattern([System.Windows.Automation.InvokePattern]::Pattern).Invoke()
    Start-Sleep -Milliseconds 900
}
function Save-Window($process, [string]$name) {
    $r = New-Object Win+Rect; [void][Win]::GetWindowRect($process.MainWindowHandle, [ref]$r)
    $b = New-Object System.Drawing.Bitmap(($r.R - $r.L), ($r.B - $r.T)); $g = [System.Drawing.Graphics]::FromImage($b)
    $dc = $g.GetHdc(); [void][Win]::PrintWindow($process.MainWindowHandle, $dc, 2); $g.ReleaseHdc($dc); $g.Dispose()
    $b.Save((Join-Path $Shots "$name.png")); $b.Dispose()
}
New-Item -ItemType Directory -Force $Shots | Out-Null
try { . (Join-Path $PSScriptRoot "live-$Step.ps1") }
catch { "STOPPED: $_"; if ($p) { Save-Window $p 'error'; [void]$p.CloseMainWindow() }; exit 1 }
