
@echo off
setlocal

set "ROOT=%~dp0"

set "DOTNET_ROOT=%ROOT%dotnet"
set "DOTNET_CLI_HOME=%ROOT%DotnetHome"
set "NUGET_PACKAGES=%ROOT%NuGet\packages"
set "NUGET_HTTP_CACHE_PATH=%ROOT%NuGet\http-cache"
set "NUGET_PLUGINS_CACHE_PATH=%ROOT%NuGet\plugins-cache"

set "DOTNET_CLI_TELEMETRY_OPTOUT=1"
set "DOTNET_NOLOGO=1"

set "PATH=%DOTNET_ROOT%;%PATH%"

if not exist "%DOTNET_ROOT%\dotnet.exe" (
    echo Portable .NET SDK not found.
    pause
    exit /b 1
)

if not exist "%DOTNET_CLI_HOME%" mkdir "%DOTNET_CLI_HOME%"
if not exist "%NUGET_PACKAGES%" mkdir "%NUGET_PACKAGES%"
if not exist "%ROOT%Projects" mkdir "%ROOT%Projects"

echo ==============================
echo Portable .NET Environment
echo ==============================

dotnet --version
dotnet msbuild -version
dotnet nuget --version

cd /d "%ROOT%Projects"

echo.
echo Development environment ready.

cmd /k

endlocal
