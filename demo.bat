@echo off
setlocal
set "ROOT_DIR=%~dp0"
where java >nul 2>nul
if errorlevel 1 (
    echo Error: Java JDK 17+ was not found in PATH.
    exit /b 1
)
java "%ROOT_DIR%scripts\DemoLauncher.java" %*
exit /b %ERRORLEVEL%
