@echo off
setlocal
rem Run from the project folder so Java can find lib and db.properties.
cd /d "%~dp0"
if not exist "lib\mysql-connector-j-*.jar" (
    echo Missing MySQL Connector/J in lib.
    exit /b 1
)
rem Compile the main class and its dependencies into bin.
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src src/app/TagNexApplication.java
if errorlevel 1 exit /b 1
rem Start the app with the compiled classes and the MySQL driver.
java -cp "bin;lib/*" app.TagNexApplication
