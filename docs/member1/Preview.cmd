@echo off
setlocal
cd /d "%~dp0..\.."
where javac >nul 2>&1 || goto :missing
where java >nul 2>&1 || goto :missing
set "out=%TEMP%\SmartParking-%RANDOM%-%RANDOM%"
mkdir "%out%" || goto :failed
set "ui=src\main\java\parking\ui"
for %%f in ("%ui%\*.java") do if /I not "%%~nxf"=="MainFrame.java" echo "%%~f">>"%out%\sources.txt"
echo "src\test\java\parking\ui\Preview.java">>"%out%\sources.txt"
javac -encoding UTF-8 --release 17 -d "%out%" @"%out%\sources.txt" || goto :failed
java -Dawt.useSystemAAFontSettings=on -cp "%out%" parking.ui.Preview || goto :failed
exit /b 0
:missing
echo Install JDK 17 or newer with java and javac on PATH, then run this file again.
:failed
pause
exit /b 1
