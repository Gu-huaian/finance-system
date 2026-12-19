@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
where node.exe >nul 2>nul || (echo Please install Node.js 22.13+ or 24 LTS. & pause & exit /b 1)
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; try { Add-Type -Path './scripts/LauncherJob.cs'; [LauncherJob]::Attach() } catch { Write-Warning ('Window cleanup unavailable. Use q to stop. ' + $_.Exception.Message) }; node.exe scripts/start.mjs; exit $LASTEXITCODE"
if errorlevel 1 (
  echo Startup failed. See README.md.
  if not defined FINANCE_BATCH_TEST pause
  exit /b 1
)
exit /b 0
