param(
    [string]$User = 'root',
    [string]$SqlFile = (Join-Path $PSScriptRoot 'init_database.sql'),
    [string]$MysqlExe = 'mysql'
)

# =====================================================================
# 数据库初始化一键脚本
# 用法：右键“使用 PowerShell 运行”，或在终端执行 .\import.ps1
# =====================================================================

if (-not (Test-Path -LiteralPath $SqlFile)) {
    Write-Host "找不到 SQL 文件: $SqlFile" -ForegroundColor Red
    exit 1
}

Write-Host "SQL 文件: $SqlFile"
Write-Host "MySQL 用户: $User"
Write-Host ""

$secure = Read-Host "请输入 MySQL 密码（输入时不显示）" -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
$plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)

# mysql 不支持交互输入密码，用进程级环境变量传递，避免命令行泄露
$env:MYSQL_PWD = $plain
# source 命令要求路径使用正斜杠
$sourcePath = $SqlFile -replace '\\', '/'

try {
    Write-Host "开始执行，请稍候..." -ForegroundColor Cyan
    & $MysqlExe -u $User --default-character-set=utf8mb4 -e "source $sourcePath"
    $code = $LASTEXITCODE

    if ($code -eq 0) {
        Write-Host ""
        Write-Host "执行成功。验证表数量：" -ForegroundColor Green
        & $MysqlExe -u $User --default-character-set=utf8mb4 -e "SELECT COUNT(*) AS table_count FROM information_schema.tables WHERE table_schema='admin_platform';"
    }
    else {
        Write-Host ""
        Write-Host "执行失败，退出码 $code。常见原因：密码错误、MySQL 未启动、SQL 语法错误。" -ForegroundColor Red
    }
}
finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    $plain = $null
}
