@echo off
rem Starts LingoTrack. The first start builds the program, which needs the internet and a few minutes.
setlocal
call "%~dp0tools\enter-project.cmd" || (pause & exit /b 1)
if not exist target\lingotrack.jar (
    echo LingoTrack hazirlaniyor, bu yalnizca ilk sefer gerekli...
    call .\mvnw.cmd -B -q -DskipTests package || (echo Program derlenemedi. & pause & exit /b 1)
)
rem Without a limit Java takes up to a quarter of the memory of the computer, though 200 MB are enough
start "LingoTrack" "%JAVA_HOME%\bin\javaw.exe" -Xmx512m -jar target\lingotrack.jar %*
exit /b 0
