@echo off
rem Called by build.cmd, start.cmd and package.cmd. Enters the project folder and finds Java 21 or newer.
rem
rem Java tools cannot read a path with letters that the code page of Windows does not know, for example the
rem Turkish dotless i on a Russian Windows. The short (8.3) name of the same folder has only simple letters.
for %%I in ("%~dp0..") do cd /d "%%~sI"

if not defined JAVA_HOME call :find_java
if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo JDK 21 bulunamadi. Kur: https://adoptium.net  Sonra JAVA_HOME degiskenini JDK klasorune ayarla.
    exit /b 1
)
for /f "tokens=2 delims== " %%V in ('findstr /b "JAVA_VERSION=" "%JAVA_HOME%\release"') do set "LINGO_JAVA=%%~V"
for /f "delims=." %%V in ("%LINGO_JAVA%") do set "LINGO_JAVA=%%V"
if %LINGO_JAVA% LSS 21 (
    echo LingoTrack icin JDK 21 veya daha yeni bir surum gerekli. Bulunan: %LINGO_JAVA%
    exit /b 1
)
exit /b 0

:find_java
for /f "delims=" %%J in ('where javac 2^>nul') do (
    for %%P in ("%%~dpJ..") do set "JAVA_HOME=%%~fP"
    exit /b 0
)
exit /b 1
