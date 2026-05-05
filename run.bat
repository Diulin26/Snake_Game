@echo off
REM Compile + run the Snake King game (Windows).
REM Requires JDK 17 or newer.

setlocal
set ROOT=%~dp0
set SRC=%ROOT%src
set OUT=%ROOT%out

if not exist "%OUT%" mkdir "%OUT%"

echo ^>^>^> Compiling...
dir /S /B "%SRC%\*.java" > "%TEMP%\sources.txt"
javac -d "%OUT%" @"%TEMP%\sources.txt"
if errorlevel 1 goto :err

echo ^>^>^> Copying resources...
if not exist "%OUT%\resources" mkdir "%OUT%\resources"
xcopy /E /I /Y "%SRC%\resources" "%OUT%\resources" > nul

echo ^>^>^> Launching...
java -cp "%OUT%" main.Main
goto :eof

:err
echo Build failed.
exit /b 1
