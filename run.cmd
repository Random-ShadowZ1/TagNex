@echo off
setlocal
cd /d "%~dp0"
if not exist "lib\mysql-connector-j-*.jar" (
    echo Missing MySQL Connector/J in lib.
    exit /b 1
)
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src src/app/TagNexApplication.java src/app/SetupUsers.java
if errorlevel 1 exit /b 1
if /i "%~1"=="--setup" (
    java -cp "bin;lib/*" app.SetupUsers
) else (
    java -cp "bin;lib/*" app.TagNexApplication
)
