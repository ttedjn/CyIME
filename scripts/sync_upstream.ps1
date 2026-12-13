<#
.SYNOPSIS
    Sync the jiancai-skin branch with upstream Cyletix/CyIME while preserving the ported Jiancai skin.
#>
param(
    [string]$UpstreamRemote = "upstream",
    [string]$UpstreamBranch = "main",
    [switch]$BuildDebug
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $repoRoot
try {
    $dirty = git status --porcelain --ignore-submodules=all
    if ($dirty) {
        throw "Working tree has uncommitted changes. Commit or stash your changes before running sync."
    }

    $currentBranch = (git branch --show-current).Trim()
    if ($currentBranch -ne "jiancai-skin") {
        Write-Host "Switching to branch jiancai-skin..."
        git checkout jiancai-skin
    }

    $backupTag = "backup/jiancai-$(Get-Date -Format 'yyyyMMdd-HHmmss')"
    git tag $backupTag
    Write-Host "Created safety backup tag: $backupTag"

    if (-not ((git remote) -contains $UpstreamRemote)) {
        git remote add $UpstreamRemote https://github.com/Cyletix/CyIME.git
    }

    Write-Host "Fetching $UpstreamRemote/$UpstreamBranch..."
    git fetch $UpstreamRemote $UpstreamBranch

    Write-Host "Rebasing jiancai-skin onto $UpstreamRemote/$UpstreamBranch..."
    git rebase "$UpstreamRemote/$UpstreamBranch"
    if ($LASTEXITCODE -ne 0) {
        Write-Warning "Rebase paused with conflicts. Resolve only the minimal hook files (SettingsPreferences.kt, ThemeSettingsScreen.kt, KeyboardView.kt), then run 'git rebase --continue', or 'git rebase --abort' to restore."
        exit $LASTEXITCODE
    }

    git submodule update --init --recursive

    if ($BuildDebug) {
        .\gradlew.bat assembleDebug --no-daemon
    }

    Write-Host "Sync complete! If you maintain a GitHub fork, push with: git push --force-with-lease origin jiancai-skin"
}
finally {
    Pop-Location
}
