@echo off
setlocal
cd /d "%~dp0"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
if not defined JAVA_HOME for /d %%J in ("%ProgramFiles%\Java\jdk-*") do if exist "%%~fJ\bin\javac.exe" set "PATH=%%~fJ\bin;%PATH%"
if not exist out mkdir out
javac -encoding UTF-8 -d out src\*.java
if errorlevel 1 goto failed
java -cp out Main
if not errorlevel 1 exit /b 0
:failed
echo Check that a JDK 11 or newer is installed and port 8080 is free.
pause
exit /b 1
