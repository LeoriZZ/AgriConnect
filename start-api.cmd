@echo off
setlocal
set "SPRING_PROFILES_ACTIVE=dev"
set "DEMO_MODE=false"
set "AGRI_LAB=false"
set "DEV_SCHEMA=public"
if /i "%~1"=="demo" (
  set "DEMO_MODE=true"
  set "DEV_SCHEMA=agri_demo"
)
cd /d "%~dp0"
if not exist ".env" (
  echo Set up .env and PostgreSQL first. See README.md.
  exit /b 1
)
if exist ".local\jdk21.0.13_1\bin\java.exe" set "JAVA_HOME=%CD%\.local\jdk21.0.13_1"
set "MVN=mvn.cmd"
for /d %%D in ("%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.16\*") do if exist "%%~fD\bin\mvn.cmd" set "MVN=%%~fD\bin\mvn.cmd"
set "PGCTL=%CD%\.local\node_modules\@embedded-postgres\windows-x64\native\bin\pg_ctl.exe"
if exist ".local\pgdata\PG_VERSION" if exist "%PGCTL%" (
  "%PGCTL%" -D ".local\pgdata" status >nul
  if errorlevel 1 (
    "%PGCTL%" -D ".local\pgdata" -l ".local\postgres.log" -o "-h 127.0.0.1 -p 55432" -w start
    if errorlevel 1 exit /b 1
  )
)
cd backend
call "%MVN%" -B -ntp package
if errorlevel 1 exit /b 1
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
if /i "%~1"=="lab" (
  cd ..\frontend
  node lab.mjs
  if errorlevel 1 exit /b 1
  exit /b 0
)
if /i "%~1"=="admin" (
  java -jar target\agriconnect-2.0.0-SNAPSHOT.jar --setup-admin --server.port=0
) else (
  java -jar target\agriconnect-2.0.0-SNAPSHOT.jar
)
