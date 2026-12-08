@echo off
setlocal
chcp 65001 >nul
rem Biên dịch dự án JavaFX và khởi chạy cửa sổ đăng nhập.
cd /d "%~dp0"
rem Neu JAVA_HOME cu khong con ton tai, dung JDK dang nam tren PATH.
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" goto java_ready
set "CLINIC_JAVA_EXE="
for /f "delims=" %%J in ('where java 2^>nul') do if not defined CLINIC_JAVA_EXE set "CLINIC_JAVA_EXE=%%J"
if not defined CLINIC_JAVA_EXE (
    echo [LOI] Khong tim thay Java. Cai JDK 21 va them vao PATH.
    if /I not "%~1"=="--check" pause
    exit /b 1
)
for %%J in ("%CLINIC_JAVA_EXE%") do set "CLINIC_JAVA_BIN=%%~dpJ"
for %%J in ("%CLINIC_JAVA_BIN%..") do set "JAVA_HOME=%%~fJ"
:java_ready
rem Ho tro Windows Authentication khi may da co thu vien JDBC native.
if exist "%~dp0.tools\sqljdbc_auth\mssql-jdbc_auth-12.8.1.x64.dll" set "PATH=%~dp0.tools\sqljdbc_auth;%PATH%"
set "CLINIC_MVN="
for /f "delims=" %%M in ('where mvn.cmd 2^>nul') do if not defined CLINIC_MVN set "CLINIC_MVN=%%M"
if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" set "CLINIC_MVN=%MAVEN_HOME%\bin\mvn.cmd"
if defined M2_HOME if exist "%M2_HOME%\bin\mvn.cmd" set "CLINIC_MVN=%M2_HOME%\bin\mvn.cmd"
if exist "%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd" set "CLINIC_MVN=%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd"
if not defined CLINIC_MVN (
    echo [LOI] Khong tim thay Maven. Cai Maven va them vao PATH hoac dat MAVEN_HOME.
    if /I not "%~1"=="--check" pause
    exit /b 1
)
echo === Dang build va chay ung dung Phong kham Nha khoa (JavaFX) ===
call "%CLINIC_MVN%" -q compile
if errorlevel 1 (
    echo [LOI] Build that bai. Kiem tra JDK 21 va thong bao loi phia tren.
    if /I not "%~1"=="--check" pause
    exit /b 1
)
if /I "%~1"=="--check" exit /b 0
call "%CLINIC_MVN%" -q javafx:run
if errorlevel 1 (
    echo [LOI] App ket thuc loi.
    pause
    exit /b 1
)
pause
exit /b 0
