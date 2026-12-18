# 数据库恢复脚本
# 用法：
#   powershell -ExecutionPolicy Bypass -File db\restore.ps1 -File db\backup\rsp_platform_20261210_220000.sql
#   powershell -ExecutionPolicy Bypass -File db\restore.ps1 -File ... -User root -Password 你的密码

param(
    [Parameter(Mandatory = $true)][string]$File,
    [string]$User = 'root',
    [string]$Password
)

$ErrorActionPreference = 'Stop'

$candidateBins = @(
    'C:\Program Files\MySQL\MySQL Server 9.7\bin',
    'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    'C:\Program Files\MySQL\MySQL Server 8.4\bin'
)
$mysqlBin = $candidateBins | Where-Object { Test-Path (Join-Path $_ 'mysql.exe') } | Select-Object -First 1
if (-not $mysqlBin) { throw '未找到 mysql，请把脚本里 $mysqlBin 改成本机 MySQL 的 bin 目录' }
$mysql    = Join-Path $mysqlBin 'mysql.exe'

if (-not (Test-Path $File))  { throw "备份文件不存在：$File" }

if (-not $Password) {
    $sec = Read-Host "请输入 $User 的 MySQL 密码" -AsSecureString
    $Password = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
}

Write-Host "开始恢复：$File"
$env:MYSQL_PWD = $Password
try {
    cmd /c "`"$mysql`" --host=127.0.0.1 --port=3306 -u$User --default-character-set=utf8mb4 < `"$File`""
    if ($LASTEXITCODE -ne 0) { throw "恢复失败，退出码 $LASTEXITCODE" }
}
finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

Write-Host '恢复完成，建议执行 db\90_check.sql 复核对象与数据量。'
