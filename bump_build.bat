@echo off
setlocal
set "GRADLE_FILE=%~dp0app\build.gradle.kts"
powershell -NoProfile -NonInteractive -NoLogo -ExecutionPolicy Bypass -Command "$f = $env:GRADLE_FILE; $u = [Text.UTF8Encoding]::new($false); $t = [IO.File]::ReadAllText($f, $u); $rx = [regex]'(?m)^(\s*versionCode\s*=\s*)(\d+)'; if (-not $rx.IsMatch($t)) { exit 1 }; $n = $rx.Replace($t, { param($m) $m.Groups[1].Value + ([int]$m.Groups[2].Value + 1) }, 1); [IO.File]::WriteAllText($f, $n, $u)"
exit /b %errorlevel%
