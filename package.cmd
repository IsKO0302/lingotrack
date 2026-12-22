@echo off
rem Makes a program that runs on a computer without Java: dist\LingoTrack\LingoTrack.exe
setlocal
call "%~dp0tools\enter-project.cmd" || exit /b 1
if not exist target\lingotrack.jar call .\mvnw.cmd -B -q -DskipTests package || exit /b 1

rem The program as a thin jar with its libraries next to it: starts faster than one big jar
if exist target\desktop-input rmdir /s /q target\desktop-input
if exist target\desktop rmdir /s /q target\desktop
"%JAVA_HOME%\bin\java.exe" -Djarmode=tools -jar target\lingotrack.jar extract --destination target\desktop-input || exit /b 1

rem jdk.localedata: names of days and languages in Turkish and Russian. $ROOTDIR: the folder of LingoTrack.exe
"%JAVA_HOME%\bin\jpackage.exe" --type app-image --name LingoTrack --app-version 1.0.0 ^
    --input target\desktop-input --main-jar lingotrack.jar --dest target\desktop ^
    --icon packaging\lingotrack.ico ^
    --add-modules java.base,java.desktop,java.instrument,java.logging,java.management,java.naming,java.scripting,java.sql,java.xml,jdk.jfr,jdk.localedata,jdk.unsupported ^
    --jlink-options "--strip-debug --no-header-files --no-man-pages" ^
    --java-options "--enable-native-access=ALL-UNNAMED" ^
    --java-options "-Xmx512m" ^
    --java-options "-Dlingotrack.home=$ROOTDIR" || exit /b 1
rem jpackage makes the program read-only, then "clean" could not delete it
attrib -r target\desktop\LingoTrack\LingoTrack.exe

rem "clean" empties target, so the program moves out of there. An older version is replaced, its data folder stays.
for %%D in (app runtime) do if exist dist\LingoTrack\%%D rmdir /s /q dist\LingoTrack\%%D
xcopy target\desktop\LingoTrack dist\LingoTrack /e /i /q /y >nul || (echo Once acik olan LingoTrack penceresini kapat. & exit /b 1)
echo dist\LingoTrack\LingoTrack.exe

rem The Java inside cannot start from a path with a letter that the code page of this Windows does not know
"%~dp0dist\LingoTrack\runtime\bin\java.exe" -version >nul 2>&1 && exit /b 0
echo.
echo DIKKAT: Bu klasorun yolunda Windows'un tanimadigi bir harf var, program buradan acilmaz.
echo dist\LingoTrack klasorunu baska bir yere kopyala, ornegin C:\LingoTrack, ve oradan ac.
exit /b 0