@echo off
rem Starts LingoTrack with example data for a presentation. They live in data\demo.db, your own words stay apart.
rem "demo yeni" prepares the data again: do it on the day of the presentation, the history ends yesterday.
setlocal
call "%~dp0tools\enter-project.cmd" || (pause & exit /b 1)
if not exist data\demo.db goto start
if /i "%~1"=="yeni" goto fresh
choice /c EH /t 15 /d H /m "Ornek veriler bugune gore yeniden hazirlansin mi? (E: evet, H: hayir)"
if errorlevel 2 goto start

:fresh
del /q data\demo.db data\demo.db-wal data\demo.db-shm 2>nul
if exist data\demo.db (
    echo Once acik olan LingoTrack penceresini kapat.
    pause
    exit /b 1
)

:start
call "%~dp0start.cmd" --spring.profiles.active=demo
