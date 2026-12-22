# The same 60 visits as live-soak.ps1, but without UI Automation: the menu is clicked with window messages
Add-Type -TypeDefinition @'
using System; using System.Runtime.InteropServices;
public static class Mouse4 {
  [StructLayout(LayoutKind.Sequential)] public struct R { public int L, T, Rt, B; }
  [DllImport("user32.dll")] static extern bool PostMessage(IntPtr h, uint m, IntPtr w, IntPtr l);
  [DllImport("user32.dll")] static extern bool GetWindowRect(IntPtr h, out R r);
  static IntPtr At(int x, int y) { return (IntPtr)((y << 16) | (x & 0xFFFF)); }
  public static void Click(IntPtr h, int x, int y) {
    PostMessage(h, 0x0200, IntPtr.Zero, At(x, y)); PostMessage(h, 0x0201, (IntPtr)1, At(x, y)); PostMessage(h, 0x0202, IntPtr.Zero, At(x, y));
  }
  public static void Turn(IntPtr h, int delta) {
    R r; GetWindowRect(h, out r); int x = r.L + (int)((r.Rt - r.L) * 0.6), y = r.T + (int)((r.B - r.T) * 0.6);
    PostMessage(h, 0x020A, (IntPtr)((delta & 0xFFFF) << 16), At(x, y));
  }
}
'@
$jdk = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot\bin'
Remove-Item -ErrorAction SilentlyContinue (Join-Path $Folder 'data\demo.db*')
$proc = Start-Process -FilePath "$jdk\javaw.exe" -ArgumentList @('-Xmx512m', '-jar', 'target\lingotrack.jar', '--spring.profiles.active=demo') -WorkingDirectory $Folder -PassThru
$p = Get-LingoWindow 60; $h = $p.MainWindowHandle; Start-Sleep 8
function Heap([string]$name) {
    [void](& "$jdk\jcmd.exe" $p.Id GC.run); Start-Sleep 1
    $info = (& "$jdk\jcmd.exe" $p.Id GC.heap_info) -join ' '
    $used = if ($info -match 'used (\d+)K') { [int]($matches[1] / 1024) } else { -1 }
    & "$jdk\jcmd.exe" $p.Id GC.class_histogram | Set-Content (Join-Path $Shots ("histo-" + ($name -replace '\D','') + ".txt"))
    $p.Refresh(); "{0,-22} heap used after full GC {1,4} MB   working set {2,4} MB" -f $name, $used, [int]($p.WorkingSet64 / 1MB)
}
Heap 'start'
for ($round = 1; $round -le 4; $round++) {
    for ($k = 0; $k -lt 15; $k++) {
        [Mouse4]::Click($h, 102, 109); Start-Sleep -Milliseconds 900
        [Mouse4]::Click($h, 109, 205); Start-Sleep -Milliseconds 900
        for ($i = 0; $i -lt 10; $i++) { [Mouse4]::Turn($h, -120); Start-Sleep -Milliseconds 25 }
        for ($i = 0; $i -lt 10; $i++) { [Mouse4]::Turn($h, 120); Start-Sleep -Milliseconds 25 }
    }
    Heap "after $($round * 15) visits"
}
Save-Window $p 'last'
[void]$p.CloseMainWindow(); [void]$p.WaitForExit(15000); "closed: $($p.HasExited)"
