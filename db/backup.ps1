# 数据库备份脚本
# 用法：
#   powershell -ExecutionPolicy Bypass -File db\backup.ps1
#   powershell -ExecutionPolicy Bypass -File db\backup.ps1 -User root -Password 你的密码
# 产物：db\backup\rsp_platform_yyyyMMdd_HHmmss.sql（保留最近 7 份）

param(
    [string]$User = 'root',
    [string]$Password
)

$ErrorActionPreference = 'Stop'

$candidateBins = @(
    'C:\Program Files\MySQL\MySQL Server 9.7\bin',
    'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    'C:\Program Files\MySQL\MySQL Server 8.4\bin'
)
$mysqlBin = $candidateBins | Where-Object { Test-Path (Join-Path $_ 'mysqldump.exe') } | Select-Object -First 1
if (-not $mysqlBin) { throw '未找到 mysqldump，请把脚本里 $mysqlBin 改成本机 MySQL 的 bin 目录' }
$mysqldump = Join-Path $mysqlBin 'mysqldump.exe'
$rootDir   = Split-Path -Parent $PSScriptRoot
$outDir    = Join-Path $rootDir 'db\backup'
if (-not (Test-Path $outDir))    { New-Item -ItemType Directory -Path $outDir | Out-Null }

if (-not $Password) {
    $sec = Read-Host "请输入 $User 的 MySQL 密码" -AsSecureString
    $Password = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
}

$stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
$file  = Join-Path $outDir "rsp_platform_$stamp.sql"
$log   = Join-Path $outDir "dump_$stamp.log"

$env:MYSQL_PWD = $Password
try {
    # 用 cmd 执行，重定向交给 cmd，避免 PowerShell 把 stderr 当异常
    $line = '"' + $mysqldump + '" --host=127.0.0.1 --port=3306 -u' + $User +
            ' --single-transaction --routines --triggers --set-gtid-purged=OFF' +
            ' --default-character-set=utf8mb4 --databases rsp_platform' +
            ' > "' + $file + '" 2> "' + $log + '"'
    cmd /c $line | Out-Null

    if (-not (Test-Path $file) -or (Get-Item $file).Length -eq 0) {
        $err = if (Test-Path $log) { Get-Content $log -Raw } else { '(无日志)' }
        throw "备份失败：$err"
    }
}
finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

$size = [math]::Round((Get-Item $file).Length / 1KB, 1)
Write-Host "备份完成：$file（$size KB）"

# 只保留最近 7 份
Get-ChildItem $outDir -Filter 'rsp_platform_*.sql' |
    Sort-Object LastWriteTime -Descending |
    Select-Object -Skip 7 |
    ForEach-Object { Remove-Item $_.FullName -Force; Write-Host "已清理旧备份：$($_.Name)" }
