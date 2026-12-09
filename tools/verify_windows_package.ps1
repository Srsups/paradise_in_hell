param([string]$Archive, [ValidateRange(1,60)][int]$TimeoutSeconds = 20)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $Archive) {
    $Archive = Join-Path $projectRoot 'lwjgl3\build\construo\dist\paradise-in-hell-gdx-winX64.zip'
}
$destination = Join-Path $projectRoot 'build\package-smoke'
New-Item -ItemType Directory -Path $destination -Force | Out-Null
Expand-Archive -LiteralPath $Archive -DestinationPath $destination -Force
$executables = @(Get-ChildItem -LiteralPath $destination -Recurse -Filter 'paradise-in-hell-gdx.exe')
if ($executables.Count -ne 1) { throw 'Expected exactly one game executable.' }
$executable = $executables[0]
if (-not (Test-Path -LiteralPath (Join-Path $executable.DirectoryName 'LEIA-ME.txt'))) {
    throw 'Player instructions are missing from the package.'
}
foreach ($diagnostic in @('--smoke-test', '--audio-smoke-test', '--display-smoke-test')) {
    $start = New-Object System.Diagnostics.ProcessStartInfo
    $start.FileName = $executable.FullName
    $start.Arguments = $diagnostic
    $start.WorkingDirectory = $projectRoot
    $start.UseShellExecute = $false
    $start.CreateNoWindow = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $start.EnvironmentVariables.Remove('JAVA_HOME')
    $start.EnvironmentVariables['PATH'] = Join-Path $env:SystemRoot 'System32'
    # OpenAL Soft's null device decodes/mixes natively without playing through the user's speakers.
    $start.EnvironmentVariables['ALSOFT_DRIVERS'] = 'null'
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $start
    $watch = [System.Diagnostics.Stopwatch]::StartNew()
    $process.Start() | Out-Null
    $stdout = $process.StandardOutput.ReadToEndAsync()
    $stderr = $process.StandardError.ReadToEndAsync()
    if (-not $process.WaitForExit($TimeoutSeconds * 1000)) {
        $process.Kill()
        $process.WaitForExit(3000) | Out-Null
        $partial = if ($stdout.IsCompleted -and $stderr.IsCompleted) { $stdout.Result + $stderr.Result } else { 'Output streams did not close after termination.' }
        $partial | Set-Content -LiteralPath (Join-Path $projectRoot "build\package-$($diagnostic.TrimStart('-')).log") -Encoding UTF8
        $process.Dispose()
        throw "Packaged game did not finish $diagnostic within $TimeoutSeconds seconds. Captured output: $partial"
    }
    $output = $stdout.Result + $stderr.Result
    $output | Set-Content -LiteralPath (Join-Path $projectRoot "build\package-$($diagnostic.TrimStart('-')).log") -Encoding UTF8
    if ($process.ExitCode -ne 0) { throw "Packaged game failed ($diagnostic): $output" }
    if ($diagnostic -eq '--display-smoke-test' -and $output -notmatch 'PACKAGED_DISPLAY_MODES_SMOKE_OK') {
        throw 'The package did not confirm its native display-mode diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_CHECKPOINT_SMOKE_OK') {
        throw 'The package did not confirm its checkpoint diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_REPORT_EXPORT_SMOKE_OK') {
        throw 'The package did not confirm its report export diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_RUN_CONTEXT_SMOKE_OK') {
        throw 'The package did not confirm its initial run context diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_XP_COMPACTION_SMOKE_OK') {
        throw 'The package did not confirm its live XP compaction diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_DIAGNOSTICS_SMOKE_OK' -or $output -notmatch 'PACKAGED_CRASH_LOG_SMOKE_OK') {
        throw 'The package did not confirm its local diagnostics and Java crash-log diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_PLAYER_MOVEMENT_SMOKE_OK') {
        throw 'The package did not confirm its diagonal player corner collision diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_CHARACTER_SHEET_SMOKE_OK') {
        throw 'The package did not confirm its character sheet and read-only progression diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_FOCUS_SMOKE_OK') {
        throw 'The package did not confirm its global focus suspension and protected return diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_FLYING_HORDE_SMOKE_OK') {
        throw 'The package did not confirm its flying horde diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_GUARDIAN_SCENE_SMOKE_OK') {
        throw 'The package did not confirm its guardian cutscene diagnostic.'
    }
    if ($output -notmatch 'PACKAGED_SCENE_GALLERY_SMOKE_OK') {
        throw 'The package did not confirm its scene gallery and isolated preview diagnostic.'
    }
    Write-Output ('NATIVE_MODE_OK: ' + $diagnostic + '; elapsedSeconds=' + [Math]::Round($watch.Elapsed.TotalSeconds,2))
    $process.Dispose()
}
Write-Output 'WINDOWS_PACKAGE_OK: bundled Java, global focus suspension/protected return, read-only character sheet/progression, diagonal player corner collision, local diagnostics/export and Java crash formatter in memory, live XP compaction without lost XP, initial run context and report page/export, scene gallery and isolated preview with packaged script, guardian cutscene and protected handoff, flying hordes and sprites, gameplay/menu/report/audio assets, checkpoints/resume/settlement, 24 native effects, streaming music via OpenAL null device, three native display modes and restored window, external working directory'
