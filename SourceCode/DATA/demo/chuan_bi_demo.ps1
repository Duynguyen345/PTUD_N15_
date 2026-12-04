<# Installs an empty database OR explicitly resets demo transactions. Never runs at app startup.
   Uses Windows SQL authentication; run as an account authorized for the specified SQL Server.
   BackupDirectory is a SERVER-side path, outside the source/package. #>
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$Server,
    [Parameter(Mandatory=$true)][ValidatePattern('^[A-Za-z][A-Za-z0-9_]{0,100}$')][string]$Database,
    [datetime]$NgayDemo = [datetime]::Today,
    [switch]$TaoMoi,
    [switch]$ResetDemo,
    [string]$BackupDirectory,
    [string]$EvidenceDirectory = (Join-Path $env:TEMP ('nhakhoa-demo-' + (Get-Date -Format 'yyyyMMdd-HHmmss')))
)
$ErrorActionPreference = 'Stop'
if ($TaoMoi -and $ResetDemo) { throw 'Choose TaoMoi OR ResetDemo.' }
if ($NgayDemo.Year -lt 2020 -or $NgayDemo.Year -gt 2099) { throw 'Demo date must be in 2020..2099.' }
if ($Database -in @('master','model','msdb','tempdb')) { throw 'System database prohibited.' }
if ($ResetDemo -and $Database -ne 'N15_PTUD_DB' -and $Database -notlike '*_TEST_*') { throw 'Reset allowed only for N15_PTUD_DB or a named _TEST_ database.' }
$sqlcmd = (Get-Command sqlcmd -ErrorAction Stop).Source
$data = Split-Path $PSScriptRoot
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss-fff'
[void](New-Item -ItemType Directory -Force -Path $EvidenceDirectory)
function Invoke-DemoSql([string]$Target, [string]$Sql, [string]$Label) {
    $path = Join-Path $EvidenceDirectory ($Label + '-' + $stamp + '.sql')
    $log = Join-Path $EvidenceDirectory ($Label + '-' + $stamp + '.log')
    [IO.File]::WriteAllText($path,$Sql,[Text.UTF8Encoding]::new($false))
    $result = & $sqlcmd -S $Server -E -C -b -r 1 -f 65001 -d $Target -i $path 2>&1
    $code = $LASTEXITCODE
    $result | Out-File -LiteralPath $log -Encoding utf8
    $result | Write-Output
    if ($code -ne 0) { throw "SQL failed: $Label. See $log" }
}
if ($ResetDemo) {
    $clinic = @(Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" | Where-Object {
        $_.CommandLine -match 'main\.App|javafx:run|javafx-maven-plugin' })
    if ($clinic.Count -gt 0) { throw 'Close the clinic app (save your edits) before resetting its data.' }
}
if ($TaoMoi) {
    Invoke-DemoSql 'master' "IF DB_ID(N'$Database') IS NOT NULL THROW 51130,'Database already exists. Nothing replaced.',1; CREATE DATABASE [$Database];" 'create'
    Invoke-DemoSql $Database ([IO.File]::ReadAllText((Join-Path $data 'schema/031_schema_day_du_may_moi.sql'))) 'schema'
} else {
    Invoke-DemoSql 'master' "IF DB_ID(N'$Database') IS NULL THROW 51131,'Database does not exist. Use TaoMoi.',1;" 'target'
}
$backupVerified = 0
if ($ResetDemo) {
    if ([string]::IsNullOrWhiteSpace($BackupDirectory)) {
        $BackupDirectory = (& $sqlcmd -S $Server -E -C -b -h -1 -W -Q "SET NOCOUNT ON; SELECT CONVERT(nvarchar(4000),SERVERPROPERTY('InstanceDefaultBackupPath'));" | Out-String).Trim()
        if ($LASTEXITCODE -ne 0 -or !$BackupDirectory -or $BackupDirectory -eq 'NULL') { throw 'Supply SQL Server writable BackupDirectory.' }
    }
    $backupPath = Join-Path $BackupDirectory ($Database + '_before_demo_' + $stamp + '.bak')
    $safeBackup = $backupPath.Replace("'","''")
    Invoke-DemoSql 'master' "BACKUP DATABASE [$Database] TO DISK=N'$safeBackup' WITH COPY_ONLY,CHECKSUM; RESTORE VERIFYONLY FROM DISK=N'$safeBackup' WITH CHECKSUM;" 'backup-verify'
    $backupVerified = 1
}
$dateText = $NgayDemo.ToString('yyyy-MM-dd')
$resetBit = [int][bool]$ResetDemo
$seed = [IO.File]::ReadAllText((Join-Path $data 'seed/033_demo_nhieu_benh_nhan.sql'))
$keywords = [IO.File]::ReadAllText((Join-Path $data 'seed/032_tu_khoa_may_moi.sql'))
$validation = [IO.File]::ReadAllText((Join-Path $PSScriptRoot 'kiem_tra_demo.sql'))
# Capture hashes inside the SAME transaction; no hashes/passwords are printed.
$capture = ''
$compare = ''
if ($ResetDemo) {
    foreach ($table in @('NhanVien','TaiKhoan','DichVu','Thuoc','HangHoa','PhongKham','MauChuyenMon')) {
        $capture += "DECLARE @before$table varbinary(32)=HASHBYTES('SHA2_256',(SELECT * FROM dbo.$table ORDER BY 1 FOR XML RAW,BINARY BASE64));`n"
        $compare += "IF @before$table<>HASHBYTES('SHA2_256',(SELECT * FROM dbo.$table ORDER BY 1 FOR XML RAW,BINARY BASE64)) THROW 51132,'Preserved master table changed: $table',1;`n"
    }
}
$combined = @"
SET XACT_ABORT ON;
SET NOCOUNT ON;
EXEC sys.sp_set_session_context @key=N'NgayDemo',@value=N'$dateText';
EXEC sys.sp_set_session_context @key=N'ChoPhepResetDemo',@value=$resetBit;
EXEC sys.sp_set_session_context @key=N'BackupDemoDaXacMinh',@value=$backupVerified;
IF $resetBit=0 AND EXISTS(SELECT 1 FROM dbo.BenhNhan)
BEGIN
    IF EXISTS(SELECT 1 FROM sys.extended_properties WHERE class=0 AND name='N15_DEMO_033')
    BEGIN
        PRINT 'Already initialized. Current data retained. Requested date does not re-date existing visits.';
        SELECT CONVERT(nvarchar(100),value) AS stored_demo_date FROM sys.extended_properties WHERE class=0 AND name='N15_DEMO_033';
        RETURN;
    END;
    THROW 51133,'Existing data retained; explicit reset required.',1;
END;
BEGIN TRY
BEGIN TRANSACTION;
$capture
DECLARE @freshCatalog bit=CASE WHEN EXISTS(SELECT 1 FROM dbo.DichVu) THEN 0 ELSE 1 END;
EXEC sys.sp_set_session_context @key=N'DanhMucMoi',@value=@freshCatalog;
$seed
$keywords
$validation
$compare
COMMIT TRANSACTION;
PRINT 'PASS: preparation committed; existing catalogs/accounts preserved.';
END TRY
BEGIN CATCH
IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
THROW;
END CATCH;
"@
Invoke-DemoSql $Database $combined 'prepare'
Write-Output "Preparation finished. Demo date: $dateText. Evidence: $EvidenceDirectory"
if ($backupVerified) { Write-Output "Verified backup: $backupPath" }
