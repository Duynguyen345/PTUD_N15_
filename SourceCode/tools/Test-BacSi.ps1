# Biên dịch và chạy nhóm kiểm thử đã chọn trên cơ sở dữ liệu kiểm thử riêng.
param([switch]$SkipBuild, [ValidateSet('All','Business','UI','ReceptionUI','Staff')][string]$Suite='All')
$ErrorActionPreference='Stop'
$project=Split-Path $PSScriptRoot -Parent
$repo=Split-Path $project -Parent
$cache=Join-Path $env:USERPROFILE '.m2/repository'
$env:JAVA_HOME=Split-Path (Split-Path (Get-Command javac.exe).Source -Parent) -Parent
$out=Join-Path $project 'target/doctor-redesign'
New-Item -ItemType Directory -Force -Path $out | Out-Null
Copy-Item -LiteralPath (Join-Path $project 'target/test-037/db.properties') -Destination (Join-Path $out 'db.properties')
if(-not (Select-String -LiteralPath (Join-Path $out 'db.properties') -SimpleMatch 'N15_Plan_Test_037_')) { throw 'Only the isolated test database is allowed.' }
if(-not $SkipBuild) {
    & mvn.cmd -o "-Dmaven.repo.local=$cache" -f (Join-Path $project 'pom.xml') package
    if($LASTEXITCODE -ne 0) { throw 'Build failed' }
}
$fx=@('base','graphics','controls','fxml') | ForEach-Object {Join-Path $cache "org/openjfx/javafx-$_/21/javafx-$_-21-win.jar"}
$jars=@('com/microsoft/sqlserver/mssql-jdbc/12.8.1.jre11/mssql-jdbc-12.8.1.jre11.jar','com/google/zxing/core/3.5.3/core-3.5.3.jar','com/google/zxing/javase/3.5.3/javase-3.5.3.jar') | ForEach-Object { Join-Path $cache $_ }
$classpath=(@($out,(Join-Path $project 'target/classes'))+$jars)-join ';'
$modulePath=$fx-join ';'
$files=Get-ChildItem (Join-Path $project 'test') -Filter '*.java' -Recurse | Select-Object -ExpandProperty FullName
& javac.exe -encoding UTF-8 --module-path $modulePath --add-modules javafx.controls,javafx.fxml -cp $classpath -d $out @files
if($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
$suites=switch($Suite) { 'Business' {@('DieuTriLienThongIT','NghiepVuHaiCaIT','LeTanLienThongIT','NhanSuTimKiemIT')} 'UI' {@('gui.DieuTriGiaoDienIT','gui.LeTanGiaoDienIT')} 'ReceptionUI' {@('gui.LeTanGiaoDienIT')} 'Staff' {@('NhanSuTimKiemIT','gui.NhanSuGiaoDienIT')} default {@('DieuTriLienThongIT','NghiepVuHaiCaIT','LeTanLienThongIT','NhanSuTimKiemIT','gui.DieuTriGiaoDienIT','gui.LeTanGiaoDienIT','gui.NhanSuGiaoDienIT')} }
Push-Location $repo
try {
    foreach($name in $suites) {
        & java.exe "-Djava.library.path=$(Join-Path $project '.tools/sqljdbc_auth')" --module-path $modulePath --add-modules javafx.controls,javafx.fxml -cp $classpath $name 2>&1 | Tee-Object -FilePath (Join-Path $out "$name.log")
        if($LASTEXITCODE -ne 0) { throw "$name failed" }
    }
} finally { Pop-Location }
