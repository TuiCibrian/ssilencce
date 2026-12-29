param([Parameter(Mandatory=$true)][string]$Action,[string]$Arg1="",[string]$Arg2="")
$adb="C:\Users\geode\AppData\Local\Android\Sdk\platform-tools\adb.exe"
$here=$PSScriptRoot
$tmp=Join-Path $here "ui-fresh.xml"
switch($Action){
 "shot" { $psi=New-Object System.Diagnostics.ProcessStartInfo; $psi.FileName=$adb; $psi.Arguments="-s emulator-5554 exec-out screencap -p"; $psi.RedirectStandardOutput=$true; $psi.UseShellExecute=$false; $psi.CreateNoWindow=$true; $p=[System.Diagnostics.Process]::Start($psi); $ms=New-Object System.IO.MemoryStream; $p.StandardOutput.BaseStream.CopyTo($ms); $p.WaitForExit(); [System.IO.File]::WriteAllBytes((Join-Path $here "screens\$Arg1.png"),$ms.ToArray()); "shot $Arg1" }
 "dump" { Remove-Item $tmp -Force -ErrorAction SilentlyContinue; & $adb shell rm -f /sdcard/ui-fresh.xml | Out-Null; & $adb shell uiautomator dump --compressed /sdcard/ui-fresh.xml 2>&1 | Out-Null; & $adb pull /sdcard/ui-fresh.xml $tmp 2>$null | Out-Null; if(-not (Test-Path $tmp)){ "DUMP FAILED"; exit 1 }; Copy-Item $tmp (Join-Path $here "$Arg1.xml") -Force; $xml=[xml](Get-Content -Raw $tmp); $xml.SelectNodes("//node[@text!='' or @content-desc!='']") | ForEach-Object { "text='{0}' desc='{1}' bounds={2}" -f $_.GetAttribute('text'),$_.GetAttribute('content-desc'),$_.GetAttribute('bounds') } | Select-Object -First 25 }
 "tap" { & $adb shell input tap $Arg1 $Arg2 | Out-Null; "tap $Arg1 $Arg2" }
}
