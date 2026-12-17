@echo off
REM Prefer live Python script (always up-to-date with Raznar Cloudflare User-Agent & latest fixes)
where pythonw >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    start "" pythonw "%~dp0scripts\panel_lite.py"
    exit
)
where python >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    start "" python "%~dp0scripts\panel_lite.py"
    exit
)
if exist "%~dp0ApexsionsPanel.exe" (
    start "" "%~dp0ApexsionsPanel.exe"
)
exit

