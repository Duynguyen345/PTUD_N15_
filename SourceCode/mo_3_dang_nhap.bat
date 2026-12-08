@echo off
setlocal
chcp 65001 >nul
rem Mở ba phiên JavaFX độc lập để trình diễn các vai trò.
cd /d "%~dp0"

if not defined JAVA_HOME (
    for /f "delims=" %%J in ('where java 2^>nul') do if not defined _JAVA_EXE set "_JAVA_EXE=%%J"
) else (
    set "_JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)
for %%J in ("%_JAVA_EXE%") do set "_JAVA_BIN=%%~dpJ"
set "_JAVAW=%_JAVA_BIN%javaw.exe"
if not exist "%_JAVAW%" set "_JAVAW=%_JAVA_EXE%"

if not exist "%~dp0target\classes\main\App.class" (
    call mvn -q compile
    if errorlevel 1 exit /b 1
)

set "M2=%USERPROFILE%\.m2\repository"
set "FX=%M2%\org\openjfx\javafx-base\21\javafx-base-21-win.jar;%M2%\org\openjfx\javafx-graphics\21\javafx-graphics-21-win.jar;%M2%\org\openjfx\javafx-controls\21\javafx-controls-21-win.jar;%M2%\org\openjfx\javafx-fxml\21\javafx-fxml-21-win.jar"
set "CP=%~dp0target\classes;%M2%\com\microsoft\sqlserver\mssql-jdbc\12.8.1.jre11\mssql-jdbc-12.8.1.jre11.jar;%M2%\com\google\zxing\core\3.5.3\core-3.5.3.jar;%M2%\com\google\zxing\javase\3.5.3\javase-3.5.3.jar"
set "NATIVE=%~dp0.tools\sqljdbc_auth"

start "App 1" "%_JAVAW%" "-Djava.library.path=%NATIVE%" --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%CP%" main.App
timeout /t 1 /nobreak >nul
start "App 2" "%_JAVAW%" "-Djava.library.path=%NATIVE%" --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%CP%" main.App
timeout /t 1 /nobreak >nul
start "App 3" "%_JAVAW%" "-Djava.library.path=%NATIVE%" --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%CP%" main.App
exit /b 0
