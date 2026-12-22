# Usage: pwsh tools/perf/live.ps1 -Folder <copy of the program with target\lingotrack.jar> -Shots <results> -Step perf
# Measures scrolling: the same steps for every build. Marks the start of each step in marks.txt (milliseconds).
Add-Type -TypeDefinition @'
using System; using System.Runtime.InteropServices;
public static class Wheel2 {
  [StructLayout(LayoutKind.Sequential)] public struct R { public int L, T, Rt, B; }
  [DllImport("user32.dll")] static extern bool PostMessage(IntPtr h, uint m, IntPtr w, IntPtr l);
  [DllImport("user32.dll")] static extern bool GetWindowRect(IntPtr h, out R r);
  public static void Turn(IntPtr h, int delta, double fx, double fy) {
    R r; GetWindowRect(h, out r); int x = r.L + (int)((r.Rt - r.L) * fx), y = r.T + (int)((r.B - r.T) * fy);
    PostMessage(h, 0x020A, (IntPtr)((delta & 0xFFFF) << 16), (IntPtr)((y << 16) | (x & 0xFFFF)));
  }
}
'@
$marks = Join-Path $Shots 'marks.txt'; Set-Content $marks ''
function Mark([string]$name) { Add-Content $marks ("{0} {1}" -f [DateTimeOffset]::Now.ToUnixTimeMilliseconds(), $name) }
function Turns([int]$count, [int]$delta, [int]$gapMs, [double]$fx = 0.6, [double]$fy = 0.6) {
    for ($i = 0; $i -lt $count; $i++) { [Wheel2]::Turn($h, $delta, $fx, $fy); Start-Sleep -Milliseconds $gapMs }
}
function Usage([string]$name) {
    $p.Refresh(); "{0,-26} CPU total {1,7} ms  memory {2,4} MB  responding {3}" -f $name, [int]$p.TotalProcessorTime.TotalMilliseconds, [int]($p.WorkingSet64 / 1MB), $p.Responding
}
& 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot\bin\javac.exe' --release 21 -d (Join-Path $Shots 'stamp') (Join-Path $PSScriptRoot 'Stamp.java')
$java = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot\bin\\javaw.exe'
$args = @('-Xmx512m', '-Djavafx.pulseLogger=true', '-Djavafx.pulseLogger.threshold=0', '-Dprism.verbose=true',
  "-XX:StartFlightRecording=filename=$(Join-Path $Shots 'run.jfr'),settings=profile", '-cp', "target\lingotrack.jar;$(Join-Path $Shots 'stamp')", 'Stamp', '--spring.profiles.active=demo')
Remove-Item -ErrorAction SilentlyContinue (Join-Path $Folder 'data\demo.db*')
$proc = Start-Process -FilePath $java -ArgumentList $args -WorkingDirectory $Folder -PassThru `
  -RedirectStandardOutput (Join-Path $Shots 'out.log') -RedirectStandardError (Join-Path $Shots 'err.log')
$p = Get-LingoWindow 60; $w = $AE::FromHandle($p.MainWindowHandle); $h = $p.MainWindowHandle
[void](Find-Named $w 'Genel Bakış' 40); Start-Sleep 4; Usage 'started'
Add-Type -AssemblyName System.Windows.Forms
function Step([string]$name) { Start-Sleep -Milliseconds 2500; Mark $name }
function Go([string]$name) { Invoke-Named $w $name }
Step 's1-dashboard'; Go 'Görsel Sözlük'; Go 'Genel Bakış'; Turns 10 -120 60; Turns 10 120 60; Usage 's1 dashboard'
Step 's2-dictionary-open'; Go 'Görsel Sözlük'
Step 's2-dictionary-fast'; Turns 30 -120 25; Start-Sleep -Milliseconds 800; Turns 30 120 25; Usage 's2 dictionary fast'
Step 's3-dictionary-slow'; Turns 12 -120 250; Turns 12 120 250; Usage 's3 dictionary slow'
Step 's4-direction'; for ($k = 0; $k -lt 8; $k++) { Turns 3 -120 30; Turns 2 120 30 }; Usage 's4 direction changes'
Step 's5-lesson-open'; Go 'Dil Bilgisi'; [void](Find-Named $w 'İlk ders' 8); Go 'İlk ders'
Step 's5-lesson'; Turns 25 -120 40; Start-Sleep -Milliseconds 800; Turns 25 120 40; Usage 's5 grammar lesson'
Step 's6-vocabulary-open'; Go 'Kelimelerim'
Step 's6-vocabulary'; Turns 25 -120 40; Start-Sleep -Milliseconds 800; Turns 25 120 40; Usage 's6 vocabulary'
Step 's7-statistics-open'; Go 'İlerlemem'
Step 's7-statistics'; Turns 20 -120 40; Start-Sleep -Milliseconds 800; Turns 20 120 40; Usage 's7 statistics'
Step 's8-dialog-open'; Go 'Kelimelerim'; Go 'Kelime ekle'
Step 's8-dialog'; Turns 15 -120 40 0.5 0.55; Start-Sleep -Milliseconds 800; Turns 15 120 40 0.5 0.55; Usage 's8 dialog'
Go 'Vazgeç'
Step 's9-switch'; Go 'Görsel Sözlük'
for ($k = 0; $k -lt 4; $k++) { Turns 8 -120 20; Go 'Genel Bakış'; Turns 4 -120 20; Go 'Görsel Sözlük' }; Usage 's9 switch while scrolling'
Step 's10-reopen'; for ($k = 0; $k -lt 10; $k++) { Go 'Genel Bakış'; Go 'Görsel Sözlük'; Turns 6 -120 25 }; Usage 's10 reopen dictionary x10'
Step 'idle-end'; $p.Refresh(); $c = $p.TotalProcessorTime.TotalMilliseconds; Start-Sleep 5; $p.Refresh(); "idle CPU over 5 s: $([int]($p.TotalProcessorTime.TotalMilliseconds - $c)) ms"
Mark 'end'; Save-Window $p 'last'
[void]$p.CloseMainWindow(); [void]$p.WaitForExit(15000); "closed: $($p.HasExited)"
