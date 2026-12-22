@echo off
rem Builds LingoTrack and runs every test: target\lingotrack.jar
rem Any words after "build" replace the goals, for example: build test -Dtest=LeitnerSchedulerTest
setlocal
call "%~dp0tools\enter-project.cmd" || exit /b 1
if "%~1"=="" (
    call .\mvnw.cmd -B clean verify
) else (
    call .\mvnw.cmd -B %*
)
exit /b %ERRORLEVEL%
