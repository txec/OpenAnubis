@echo off
setlocal
cd /d "%~dp0"

rem --- resolve JAVA_HOME if missing or invalid -------------------------------
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" goto :java_ok
set "JAVA_EXE="
for /d %%D in ("C:\Program Files\Java\jdk-21*") do if exist "%%~fD\bin\java.exe" set "JAVA_EXE=%%~fD"
if not defined JAVA_EXE for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-21*") do if exist "%%~fD\bin\java.exe" set "JAVA_EXE=%%~fD"
if not defined JAVA_EXE for /d %%D in ("%USERPROFILE%\.jdks\*21*") do if exist "%%~fD\bin\java.exe" set "JAVA_EXE=%%~fD"
if not defined JAVA_EXE (
    echo [build] no JDK 21 found - install one or set JAVA_HOME
    exit /b 1
)
set "JAVA_HOME=%JAVA_EXE%"
:java_ok
echo [build] JAVA_HOME=%JAVA_HOME%

echo [build] openanubis - gradle clean build
call gradlew.bat --no-daemon clean build
if errorlevel 1 (
    echo [build] FAILED
    exit /b 1
)

echo [build] artifacts:
for /r "%~dp0build\libs" %%f in (*.jar) do echo   %%f
echo [build] OK
endlocal
