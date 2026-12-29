#Requires -Version 5.1
<#
.SYNOPSIS
    Export the staged integrated run-9 fix-wave tree relative to the pre-risk04 baseline.

.DESCRIPTION
    Reconstructs BASE + patches/run9-FINAL-pre-risk04.patch in an isolated temporary
    GIT_INDEX_FILE, then writes two baseline-relative alternatives:
      patches/run9-FINAL.patch
      patches/run9-fixwave.patch
    Both are incremental from the pre-risk04 baseline (identical artifacts are acceptable);
    they are alternatives, not cumulative patches.

    Uses the current STAGED integration index, not a worker snapshot, and never changes that
    index or git history. The main repository is untouched. Output prints only patch metadata.

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\export-run9-fixwave.ps1 -ValidateOnly
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\export-run9-fixwave.ps1
#>
param(
    [switch]$ValidateOnly
)

$ErrorActionPreference = 'Stop'

$Integration = 'C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9'
$Orchestra = 'C:\Users\geode\Documents\Repos\ssilencce-orchestra'
$BaseFile = Join-Path $Orchestra 'BASE'
$PreRiskPatch = Join-Path $Orchestra 'patches\run9-FINAL-pre-risk04.patch'
$OutFinal = Join-Path $Orchestra 'patches\run9-FINAL.patch'
$OutFixwave = Join-Path $Orchestra 'patches\run9-fixwave.patch'
$Pathspec = @(
    '.',
    ':(exclude).opencode/plugin/check.ts',
    ':(exclude)opencode.json',
    ':(exclude).orchestra',
    ':(exclude,icase)*.png'
)

foreach ($required in @($Integration, $Orchestra, $BaseFile, $PreRiskPatch)) {
    if (-not (Test-Path -LiteralPath $required)) {
        throw "Required path not found: $required"
    }
}
if (-not (Test-Path -LiteralPath (Join-Path $Integration '.git'))) {
    throw "Integration git directory not found: $Integration"
}

$base = (Get-Content -LiteralPath $BaseFile -Raw).Trim()
if ($base -notmatch '^[0-9a-f]{40}$') {
    throw "Invalid BASE commit: '$base'"
}

function Invoke-IntegrationGit {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Arguments)
    $output = & git -C $script:Integration @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "git $($Arguments -join ' ') failed: $output"
    }
    return $output
}

function Set-IsolatedIndex {
    param([string]$Path)
    $env:GIT_INDEX_FILE = $Path
}

function Restore-Environment {
    if ($script:HadIndexValue) {
        $env:GIT_INDEX_FILE = $script:OldIndexValue
    } else {
        Remove-Item Env:GIT_INDEX_FILE -ErrorAction SilentlyContinue
    }
}

$script:HadIndexValue = Test-Path Env:GIT_INDEX_FILE
$script:OldIndexValue = $env:GIT_INDEX_FILE
$tempRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
$tempLeaf = 'ssilencce-run9-fixwave-' + [guid]::NewGuid().ToString('N') + '.index'
$tempIndex = Join-Path $tempRoot $tempLeaf
$baselineTree = $null
$currentTree = $null

try {
    Set-IsolatedIndex $tempIndex
    Invoke-IntegrationGit read-tree $base | Out-Null
    Invoke-IntegrationGit apply --cached --binary --whitespace=nowarn --quiet $PreRiskPatch | Out-Null
    $baselineTree = ((Invoke-IntegrationGit write-tree) | Select-Object -Last 1).Trim()
    if ($baselineTree -notmatch '^[0-9a-f]{40}$') {
        throw "Could not write the reconstructed baseline tree: '$baselineTree'"
    }

    Restore-Environment
    $currentTree = ((Invoke-IntegrationGit write-tree) | Select-Object -Last 1).Trim()
    if ($currentTree -notmatch '^[0-9a-f]{40}$') {
        throw "Could not write the current staged tree: '$currentTree'"
    }
    if ($currentTree -eq $baselineTree) {
        throw 'The staged integration tree equals the reconstructed baseline; no patch to export.'
    }

    if ($ValidateOnly) {
        Write-Output "BASELINE_TREE=$baselineTree"
        Write-Output "CURRENT_TREE=$currentTree"
        Write-Output 'VALIDATION=RECONSTRUCTED_ONLY'
        return
    }

    $results = @()
    foreach ($outPath in @($OutFinal, $OutFixwave)) {
        if (Test-Path -LiteralPath $outPath) {
            Remove-Item -LiteralPath $outPath -Force
        }
        $diffArgs = @(
            'diff', '--cached', '--binary', "--output=$outPath", $baselineTree
        ) + @('--') + $Pathspec
        Invoke-IntegrationGit @diffArgs | Out-Null
        if (-not (Test-Path -LiteralPath $outPath)) {
            throw "Patch was not written: $outPath"
        }
        $item = Get-Item -LiteralPath $outPath
        if ($item.Length -le 0) {
            throw "Patch is empty: $outPath"
        }
        $results += [pscustomobject]@{
            Path = $outPath
            Bytes = $item.Length
            Sha256 = (Get-FileHash -LiteralPath $outPath -Algorithm SHA256).Hash
        }
    }

    Set-IsolatedIndex $tempIndex
    foreach ($result in $results) {
        Invoke-IntegrationGit apply --cached --check --binary --whitespace=nowarn --quiet $result.Path | Out-Null
        $result | Add-Member -NotePropertyName Validation -NotePropertyValue 'OK'
    }

    Restore-Environment
    foreach ($result in $results) {
        Write-Output "PATCH=$($result.Path)"
        Write-Output "BYTES=$($result.Bytes)"
        Write-Output "SHA256=$($result.Sha256)"
        Write-Output "BASELINE_TREE=$baselineTree"
        Write-Output "CURRENT_TREE=$currentTree"
        Write-Output "VALIDATION=$($result.Validation)"
    }
} finally {
    Restore-Environment
    if (Test-Path -LiteralPath $tempIndex) {
        $fullTemp = [System.IO.Path]::GetFullPath($tempIndex)
        $leaf = Split-Path -Path $fullTemp -Leaf
        if (
            $fullTemp.StartsWith($tempRoot, [System.StringComparison]::OrdinalIgnoreCase) -and
            $leaf.StartsWith('ssilencce-run9-fixwave-', [System.StringComparison]::OrdinalIgnoreCase)
        ) {
            Remove-Item -LiteralPath $fullTemp -Force -ErrorAction SilentlyContinue
        }
    }
}
