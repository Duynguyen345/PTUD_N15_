# Khởi chạy bản JavaFX đã biên dịch và lưu nhật ký của phiên làm việc.
param()
$ErrorActionPreference='Stop'
$project=Split-Path $PSScriptRoot -Parent
$repo=Split-Path $project -Parent
$cache=Join-Path $env:USERPROFILE '.m2/repository'
$java=Join-Path (Split-Path (Get-Command java.exe).Source -Parent) 'javaw.exe'
$classes=Join-Path $project 'target/classes'
$native=Join-Path $project '.tools/sqljdbc_auth'
$config=Join-Path $classes 'db.properties'
if(-not (Test-Path -LiteralPath (Join-Path $classes 'gui/NhanVienView.class'))) { throw 'Build the project before starting the new UI.' }
if(-not (Select-String -LiteralPath $config -Pattern 'databaseName=N15_PTUD_DB(?:;|$)' -Quiet)) { throw 'Expected the live N15_PTUD_DB configuration.' }
$fx=@('base','graphics','controls','fxml') | ForEach-Object {Join-Path $cache "org/openjfx/javafx-$_/21/javafx-$_-21-win.jar"}
$jars=@('com/microsoft/sqlserver/mssql-jdbc/12.8.1.jre11/mssql-jdbc-12.8.1.jre11.jar','com/google/zxing/core/3.5.3/core-3.5.3.jar','com/google/zxing/javase/3.5.3/javase-3.5.3.jar') | ForEach-Object {Join-Path $cache $_}
foreach($file in @($java,$config,(Join-Path $native 'mssql-jdbc_auth-12.8.1.x64.dll'))+$fx+$jars) {
    if(-not(Test-Path -LiteralPath $file)){throw "Missing runtime file: $file"}
}
$runDir=Join-Path $project ('target/live-staff-'+(Get-Date -Format 'yyyyMMdd-HHmmss'))
New-Item -ItemType Directory -Path $runDir -Force | Out-Null
$modulePath=$fx -join ';'
$classpath=(@($classes)+$jars) -join ';'
$launchArgs=@("-Djava.library.path=`"$native`"",'--module-path',"`"$modulePath`"",'--add-modules','javafx.controls,javafx.fxml','-cp',"`"$classpath`"",'main.App')
$process=Start-Process -FilePath $java -ArgumentList $launchArgs -WorkingDirectory $repo -WindowStyle Normal -RedirectStandardOutput (Join-Path $runDir 'app.out.log') -RedirectStandardError (Join-Path $runDir 'app.err.log') -PassThru
$process.Id | Set-Content -LiteralPath (Join-Path $runDir 'app.pid')
$runDir | Set-Content -LiteralPath (Join-Path $project 'target/current-live-staff-dir.txt')
Write-Output "Started PID $($process.Id); logs: $runDir"
