param([string]$Serial = "emulator-5554", [string]$Package = "com.ssilencce.debug")
$adb = "C:\Users\geode\AppData\Local\Android\Sdk\platform-tools\adb.exe"
$dump = & $adb -s $Serial shell dumpsys notification --noredact 2>&1
$block = New-Object System.Collections.Generic.List[string]
$inside = $false
foreach ($line in $dump) {
    if ($line -match "NotificationRecord\(.*pkg=$([regex]::Escape($Package)) ") {
        $inside = $true
    } elseif ($inside -and $line -match "NotificationRecord\(") {
        $inside = $false
    }
    if ($inside) { $block.Add($line) }
}
$update = $block | Select-String -Pattern "mUpdateTimeMs=(\d+)" | Select-Object -First 1
$creation = $block | Select-String -Pattern "mCreationTimeMs=(\d+)" | Select-Object -First 1
$flags = $block | Select-String -Pattern "^\s+flags=" | Select-Object -First 1
if ($update) { "mUpdateTimeMs=$($update.Matches[0].Groups[1].Value)" } else { "mUpdateTimeMs=NOT_FOUND" }
if ($creation) { "mCreationTimeMs=$($creation.Matches[0].Groups[1].Value)" }
if ($flags) { "flags=$($flags.Line.Trim())" }
"records=$($block.Count)"
