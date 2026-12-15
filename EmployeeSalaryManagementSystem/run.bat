@echo off
rem Usage: run.bat        (run the program)
rem        run.bat test   (run the test cases)
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
javac -d out src\*.java src\model\*.java src\payroll\*.java src\exception\*.java src\repository\*.java src\service\*.java src\concurrency\*.java src\util\*.java tests\TestRunner.java
if errorlevel 1 exit /b 1
if "%1"=="test" (java -cp "out;lib/*" TestRunner) else if "%1"=="gui" (java -cp "out;lib/*" PayrollApp) else (java -cp "out;lib/*" Main)
