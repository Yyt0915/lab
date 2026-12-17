# 数据库恢复脚本（人员2 阶段二 · 人员3 代建）
# 用法：
#   powershell -ExecutionPolicy Bypass -File db\restore.ps1 -File db\backup\rsp_platform_20261210_220000.sql
#   powershell -ExecutionPolicy Bypass -File db\restore.ps1 -File ... -User root -Password 你的密码

param(
    [Parameter(Mandatory = $true)][string]$File,
    [string]$User = 'root',
    [string]$Password
)

$ErrorActionPreference = 'Stop'

$mysqlBin = 'C:\Program Files\MySQL\MySQL Server 9.7\bin'
$mysql    = Join-Path $mysqlBin 'mysql.exe'

if (-not (Test-Path $mysql)) { throw "找不到 mysql：$mysql" }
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
