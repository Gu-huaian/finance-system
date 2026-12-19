@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
echo 请先启动 start.cmd 并等待 READY。本工具只创建新账号，不重置已有账号。
set "DEMO_NAME=demo%RANDOM%%RANDOM%"
node tests\defense.mjs --prepare "%DEMO_NAME%"
if errorlevel 1 (
  echo 创建失败，请检查网站是否已启动。
) else (
  echo 账号 %DEMO_NAME%
  if not defined DEMO_PASSWORD echo 演示密码 show123456
)
pause
