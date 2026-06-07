#requires -RunAsAdministrator
<#
.SYNOPSIS
    北斗工程岸基端 — 一键启动脚本
.DESCRIPTION
    按顺序启动 MariaDB → 后端 → 前端，检查端口和串口状态。
    需要管理员权限（用于启动/停止 Windows 服务）。
.NOTES
    执行前请确保已配置好 JDK 17、Maven、Node.js、MariaDB。
#>

param(
    [switch]$SkipDB,      # 跳过数据库启动
    [switch]$SkipBackend, # 跳过后端启动
    [switch]$SkipFrontend,# 跳过前端启动
    [switch]$NoSerial     # 禁用串口检查
)

$ErrorActionPreference = "Stop"

# 颜色定义
$OK = "Green"
$WARN = "Yellow"
$ERR = "Red"
$INFO = "Cyan"

# 项目路径（脚本位于 beidou/beidou/scripts/，项目根目录向上两级）
$ScriptDir = Split-Path -Parent $PSScriptRoot
$ProjectRoot = Split-Path -Parent $ScriptDir
$BackendDir = Join-Path $ProjectRoot "beidou\beidou"
$FrontendDir = Join-Path $ProjectRoot "beidou-vue\beidou-vue"

Write-Host "========================================" -ForegroundColor $INFO
Write-Host "  北斗工程岸基端 — 一键启动" -ForegroundColor $INFO
Write-Host "========================================" -ForegroundColor $INFO
Write-Host ""
Write-Host "项目根目录: $ProjectRoot" -ForegroundColor $INFO
Write-Host "后端目录:   $BackendDir" -ForegroundColor $INFO
Write-Host "前端目录:   $FrontendDir" -ForegroundColor $INFO
Write-Host ""

# ==================== 辅助函数 ====================

function Test-PortInUse {
    param([int]$Port)
    $conn = Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue
    return $conn -ne $null
}

function Get-ProcessByPort {
    param([int]$Port)
    $conn = Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($conn) {
        return Get-Process -Id $conn.OwningProcess -ErrorAction SilentlyContinue
    }
    return $null
}

function Test-ServiceRunning {
    param([string]$Name)
    $svc = Get-Service -Name $Name -ErrorAction SilentlyContinue
    if (-not $svc) { return $false }
    return $svc.Status -eq "Running"
}

# ==================== 1. 检查环境 ====================

Write-Host "[1/5] 检查运行环境..." -ForegroundColor $INFO

# JDK
$javaVer = java -version 2>&1 | Select-Object -First 1
if ($javaVer -match "17\.") {
    Write-Host "  ✓ JDK 17 已就绪: $javaVer" -ForegroundColor $OK
} else {
    Write-Host "  ✗ JDK 17 未找到或版本不对，当前: $javaVer" -ForegroundColor $ERR
    exit 1
}

# Maven（可选，IDEA 内置也可）
$mvn = Get-Command mvn -ErrorAction SilentlyContinue
if ($mvn) {
    Write-Host "  ✓ Maven 命令可用" -ForegroundColor $OK
} else {
    Write-Host "  ⚠ Maven 命令未找到，将尝试使用 IDEA 或手动编译" -ForegroundColor $WARN
}

# Node.js
$nodeVer = node -v 2>$null
if ($nodeVer) {
    Write-Host "  ✓ Node.js: $nodeVer" -ForegroundColor $OK
} else {
    Write-Host "  ✗ Node.js 未安装" -ForegroundColor $ERR
    exit 1
}

Write-Host ""

# ==================== 2. 启动数据库 ====================

if (-not $SkipDB) {
    Write-Host "[2/5] 启动 MariaDB..." -ForegroundColor $INFO

    $dbRunning = Test-ServiceRunning "MariaDB"
    if (-not $dbRunning) {
        $dbRunning = Test-ServiceRunning "MySQL"
    }

    if ($dbRunning) {
        Write-Host "  ✓ MariaDB/MySQL 已在运行" -ForegroundColor $OK
    } else {
        try {
            Start-Service -Name "MariaDB" -ErrorAction Stop
            Write-Host "  ✓ MariaDB 服务已启动" -ForegroundColor $OK
        } catch {
            try {
                Start-Service -Name "MySQL" -ErrorAction Stop
                Write-Host "  ✓ MySQL 服务已启动" -ForegroundColor $OK
            } catch {
                Write-Host "  ✗ 无法启动 MariaDB/MySQL 服务，请手动启动后再试" -ForegroundColor $ERR
                Write-Host "    错误: $_" -ForegroundColor $ERR
                exit 1
            }
        }
    }

    # 等待端口就绪
    $retries = 0
    while (-not (Test-PortInUse 3306) -and $retries -lt 10) {
        Start-Sleep -Seconds 1
        $retries++
    }

    if (Test-PortInUse 3306) {
        Write-Host "  ✓ 端口 3306 已监听" -ForegroundColor $OK
    } else {
        Write-Host "  ✗ 端口 3306 未监听，数据库可能启动失败" -ForegroundColor $ERR
        exit 1
    }
} else {
    Write-Host "[2/5] 跳过数据库启动（-SkipDB）" -ForegroundColor $WARN
}

Write-Host ""

# ==================== 3. 检查端口占用 ====================

Write-Host "[3/5] 检查端口占用..." -ForegroundColor $INFO

$ports = @(
    @{ Port=8080; Name="后端";   Skip=$SkipBackend },
    @{ Port=5173; Name="前端";   Skip=$SkipFrontend }
)

foreach ($p in $ports) {
    if ($p.Skip) { continue }
    if (Test-PortInUse $p.Port) {
        $proc = Get-ProcessByPort $p.Port
        Write-Host "  ⚠ $($p.Name) 端口 $($p.Port) 已被占用" -ForegroundColor $WARN
        if ($proc) {
            Write-Host "    占用进程: $($proc.ProcessName) (PID: $($proc.Id))" -ForegroundColor $WARN
        }
        $resp = Read-Host "    是否强制结束该进程? [Y/N]"
        if ($resp -eq "Y" -or $resp -eq "y") {
            Stop-Process -Id $proc.Id -Force
            Write-Host "    ✓ 已结束进程" -ForegroundColor $OK
            Start-Sleep -Seconds 2
        } else {
            Write-Host "  ✗ 端口冲突未解决，退出" -ForegroundColor $ERR
            exit 1
        }
    } else {
        Write-Host "  ✓ $($p.Name) 端口 $($p.Port) 可用" -ForegroundColor $OK
    }
}

Write-Host ""

# ==================== 4. 检查串口（可选） ====================

if (-not $NoSerial) {
    Write-Host "[4/5] 检查串口 COM25..." -ForegroundColor $INFO
    try {
        $ports = [System.IO.Ports.SerialPort]::GetPortNames()
        if ($ports -contains "COM25") {
            Write-Host "  ✓ COM25 可用" -ForegroundColor $OK
        } else {
            Write-Host "  ⚠ COM25 未找到，可用串口: $($ports -join ', ')" -ForegroundColor $WARN
            Write-Host "    后端将尝试连接 COM25，如果失败请检查设备连接" -ForegroundColor $WARN
        }
    } catch {
        Write-Host "  ⚠ 无法枚举串口: $_" -ForegroundColor $WARN
    }
} else {
    Write-Host "[4/5] 跳过串口检查（-NoSerial）" -ForegroundColor $WARN
}

Write-Host ""

# ==================== 5. 启动服务 ====================

Write-Host "[5/5] 启动应用服务..." -ForegroundColor $INFO

# 启动后端
if (-not $SkipBackend) {
    Write-Host "  → 启动后端..." -ForegroundColor $INFO
    if (-not (Test-Path $BackendDir)) {
        Write-Host "  ✗ 后端目录不存在: $BackendDir" -ForegroundColor $ERR
        exit 1
    }

    # 在新窗口启动后端，避免阻塞脚本
    $backendCmd = "cd `"$BackendDir`"; Write-Host '启动后端中...' -ForegroundColor Cyan; if (Get-Command mvn -ErrorAction SilentlyContinue) { mvn spring-boot:run } else { Write-Host 'Maven 未找到，请使用 IDEA 手动启动后端' -ForegroundColor Red; pause }"
    Start-Process powershell -ArgumentList "-NoExit", "-Command", $backendCmd -WindowStyle Normal

    Write-Host "  ✓ 后端启动命令已发送（新窗口）" -ForegroundColor $OK
    Write-Host "    等待后端就绪..." -ForegroundColor $INFO

    # 等待后端端口就绪
    $retries = 0
    while (-not (Test-PortInUse 8080) -and $retries -lt 30) {
        Start-Sleep -Seconds 2
        $retries++
        Write-Host "." -NoNewline -ForegroundColor $INFO
    }
    Write-Host ""

    if (Test-PortInUse 8080) {
        Write-Host "  ✓ 后端已就绪 (http://localhost:8080/api)" -ForegroundColor $OK
    } else {
        Write-Host "  ⚠ 后端端口未监听，请检查新窗口中的错误信息" -ForegroundColor $WARN
    }
} else {
    Write-Host "  → 跳过后端启动（-SkipBackend）" -ForegroundColor $WARN
}

Write-Host ""

# 启动前端
if (-not $SkipFrontend) {
    Write-Host "  → 启动前端..." -ForegroundColor $INFO
    if (-not (Test-Path $FrontendDir)) {
        Write-Host "  ✗ 前端目录不存在: $FrontendDir" -ForegroundColor $ERR
        exit 1
    }

    # 检查 node_modules
    $nmPath = Join-Path $FrontendDir "node_modules"
    if (-not (Test-Path $nmPath)) {
        Write-Host "    首次运行，正在安装依赖..." -ForegroundColor $INFO
        $installCmd = "cd `"$FrontendDir`"; npm install"
        Start-Process powershell -ArgumentList "-Command", $installCmd -Wait -WindowStyle Hidden
        Write-Host "    ✓ 依赖安装完成" -ForegroundColor $OK
    }

    # 在新窗口启动前端
    $frontendCmd = "cd `"$FrontendDir`"; Write-Host '启动前端中...' -ForegroundColor Cyan; npm run dev"
    Start-Process powershell -ArgumentList "-NoExit", "-Command", $frontendCmd -WindowStyle Normal

    Write-Host "  ✓ 前端启动命令已发送（新窗口）" -ForegroundColor $OK
} else {
    Write-Host "  → 跳过前端启动（-SkipFrontend）" -ForegroundColor $WARN
}

Write-Host ""
Write-Host "========================================" -ForegroundColor $INFO
Write-Host "  启动流程完成" -ForegroundColor $INFO
Write-Host "========================================" -ForegroundColor $INFO
Write-Host ""
if (-not $SkipBackend) {
    Write-Host "  后端 API:   http://localhost:8080/api" -ForegroundColor $INFO
}
if (-not $SkipFrontend) {
    Write-Host "  前端页面:   http://localhost:5173" -ForegroundColor $INFO
}
Write-Host ""
Write-Host "  停止服务请运行: .\scripts\stop-all.ps1" -ForegroundColor $WARN
Write-Host ""

# 保持窗口打开（如果不是从其他脚本调用的）
if (-not $MyInvocation.ExpectingInput) {
    Write-Host "按 Enter 键关闭此窗口..." -ForegroundColor $INFO
    Read-Host
}
