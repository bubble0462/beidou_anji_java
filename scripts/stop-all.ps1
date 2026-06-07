#requires -RunAsAdministrator
<#
.SYNOPSIS
    北斗工程岸基端 — 一键停止脚本
.DESCRIPTION
    停止前端 → 后端 → MariaDB，释放端口和串口占用。
    需要管理员权限（用于停止 Windows 服务）。
.NOTES
    安全停止，不会强制结束非项目进程。
#>

param(
    [switch]$KeepDB,      # 保留数据库运行
    [switch]$Force        # 强制结束（不确认）
)

$ErrorActionPreference = "Stop"

# 颜色定义
$OK = "Green"
$WARN = "Yellow"
$ERR = "Red"
$INFO = "Cyan"

Write-Host "========================================" -ForegroundColor $INFO
Write-Host "  北斗工程岸基端 — 一键停止" -ForegroundColor $INFO
Write-Host "========================================" -ForegroundColor $INFO
Write-Host ""

# ==================== 辅助函数 ====================

function Test-PortInUse {
    param([int]$Port)
    $conn = Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue
    return $conn -ne $null
}

function Stop-ProcessByPort {
    param(
        [int]$Port,
        [string]$FriendlyName
    )
    $conn = Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($conn) {
        $proc = Get-Process -Id $conn.OwningProcess -ErrorAction SilentlyContinue
        if ($proc) {
            if (-not $Force) {
                $resp = Read-Host "  发现 $($FriendlyName) 进程 '$($proc.ProcessName)' (PID: $($proc.Id))，是否结束? [Y/N]"
                if ($resp -ne "Y" -and $resp -ne "y") {
                    Write-Host "  → 跳过 $($FriendlyName)" -ForegroundColor $WARN
                    return $false
                }
            }
            Stop-Process -Id $proc.Id -Force -ErrorAction Stop
            Write-Host "  ✓ 已结束 $($FriendlyName) (PID: $($proc.Id))" -ForegroundColor $OK
            return $true
        }
    }
    return $false
}

# ==================== 1. 停止前端 ====================

Write-Host "[1/4] 停止前端服务 (端口 5173)..." -ForegroundColor $INFO

if (Test-PortInUse 5173) {
    # 前端通常是 Node.js 进程
    $stopped = Stop-ProcessByPort -Port 5173 -FriendlyName "前端 (Node/Vite)"
    if (-not $stopped) {
        # 尝试按进程名查找
        $nodeProcs = Get-Process -Name "node" -ErrorAction SilentlyContinue
        foreach ($proc in $nodeProcs) {
            try {
                # 检查该 node 进程是否监听 5173
                $conns = Get-NetTCPConnection -OwningProcess $proc.Id -LocalPort 5173 -ErrorAction SilentlyContinue
                if ($conns) {
                    if (-not $Force) {
                        $resp = Read-Host "  发现 Node 进程 (PID: $($proc.Id)) 监听 5173，是否结束? [Y/N]"
                        if ($resp -ne "Y" -and $resp -ne "y") { continue }
                    }
                    Stop-Process -Id $proc.Id -Force
                    Write-Host "  ✓ 已结束前端 Node 进程 (PID: $($proc.Id))" -ForegroundColor $OK
                    break
                }
            } catch {
                # 忽略权限不足的错误
            }
        }
    }
} else {
    Write-Host "  → 端口 5173 未占用，前端可能已停止" -ForegroundColor $WARN
}

# 再次确认
Start-Sleep -Seconds 1
if (Test-PortInUse 5173) {
    Write-Host "  ⚠ 端口 5173 仍被占用，请手动检查" -ForegroundColor $WARN
} else {
    Write-Host "  ✓ 前端已停止" -ForegroundColor $OK
}

Write-Host ""

# ==================== 2. 停止后端 ====================

Write-Host "[2/4] 停止后端服务 (端口 8080)..." -ForegroundColor $INFO

if (Test-PortInUse 8080) {
    $stopped = Stop-ProcessByPort -Port 8080 -FriendlyName "后端 (Java)"
    if (-not $stopped) {
        # 尝试查找所有 Java 进程
        $javaProcs = Get-Process -Name "java" -ErrorAction SilentlyContinue
        if ($javaProcs) {
            Write-Host "  发现 Java 进程:" -ForegroundColor $INFO
            foreach ($proc in $javaProcs) {
                Write-Host "    - PID: $($proc.Id), 启动时间: $($proc.StartTime)" -ForegroundColor $INFO
            }
            if (-not $Force) {
                $resp = Read-Host "  是否结束所有 Java 进程? [Y/N]"
                if ($resp -eq "Y" -or $resp -eq "y") {
                    foreach ($proc in $javaProcs) {
                        Stop-Process -Id $proc.Id -Force
                        Write-Host "  ✓ 已结束 Java 进程 (PID: $($proc.Id))" -ForegroundColor $OK
                    }
                }
            } else {
                foreach ($proc in $javaProcs) {
                    Stop-Process -Id $proc.Id -Force
                    Write-Host "  ✓ 已结束 Java 进程 (PID: $($proc.Id))" -ForegroundColor $OK
                }
            }
        }
    }
} else {
    Write-Host "  → 端口 8080 未占用，后端可能已停止" -ForegroundColor $WARN
}

# 再次确认
Start-Sleep -Seconds 1
if (Test-PortInUse 8080) {
    Write-Host "  ⚠ 端口 8080 仍被占用，请手动检查" -ForegroundColor $WARN
} else {
    Write-Host "  ✓ 后端已停止" -ForegroundColor $OK
}

Write-Host ""

# ==================== 3. 释放串口（提醒） ====================

Write-Host "[3/4] 检查串口 COM25..." -ForegroundColor $INFO

try {
    $ports = [System.IO.Ports.SerialPort]::GetPortNames()
    if ($ports -contains "COM25") {
        Write-Host "  → COM25 仍可用（串口设备未断开）" -ForegroundColor $INFO
    } else {
        Write-Host "  → COM25 未找到（串口设备可能已断开）" -ForegroundColor $INFO
    }
} catch {
    Write-Host "  ⚠ 无法检查串口状态" -ForegroundColor $WARN
}

Write-Host ""

# ==================== 4. 停止数据库 ====================

if (-not $KeepDB) {
    Write-Host "[4/4] 停止 MariaDB..." -ForegroundColor $INFO

    $mariaSvc = Get-Service -Name "MariaDB" -ErrorAction SilentlyContinue
    $mysqlSvc = Get-Service -Name "MySQL" -ErrorAction SilentlyContinue

    if ($mariaSvc -and $mariaSvc.Status -eq "Running") {
        if (-not $Force) {
            $resp = Read-Host "  是否停止 MariaDB 服务? [Y/N]"
            if ($resp -eq "Y" -or $resp -eq "y") {
                Stop-Service -Name "MariaDB" -Force
                Write-Host "  ✓ MariaDB 服务已停止" -ForegroundColor $OK
            } else {
                Write-Host "  → 保留 MariaDB 运行" -ForegroundColor $WARN
            }
        } else {
            Stop-Service -Name "MariaDB" -Force
            Write-Host "  ✓ MariaDB 服务已停止" -ForegroundColor $OK
        }
    } elseif ($mysqlSvc -and $mysqlSvc.Status -eq "Running") {
        if (-not $Force) {
            $resp = Read-Host "  是否停止 MySQL 服务? [Y/N]"
            if ($resp -eq "Y" -or $resp -eq "y") {
                Stop-Service -Name "MySQL" -Force
                Write-Host "  ✓ MySQL 服务已停止" -ForegroundColor $OK
            } else {
                Write-Host "  → 保留 MySQL 运行" -ForegroundColor $WARN
            }
        } else {
            Stop-Service -Name "MySQL" -Force
            Write-Host "  ✓ MySQL 服务已停止" -ForegroundColor $OK
        }
    } else {
        Write-Host "  → MariaDB/MySQL 未运行或不是 Windows 服务" -ForegroundColor $WARN
    }
} else {
    Write-Host "[4/4] 保留数据库运行（-KeepDB）" -ForegroundColor $WARN
}

Write-Host ""
Write-Host "========================================" -ForegroundColor $INFO
Write-Host "  停止流程完成" -ForegroundColor $INFO
Write-Host "========================================" -ForegroundColor $INFO
Write-Host ""
Write-Host "  端口状态:" -ForegroundColor $INFO
Write-Host "    8080 (后端): $((-not (Test-PortInUse 8080)) ? '✓ 已释放' : '⚠ 仍占用')" -ForegroundColor $(if (-not (Test-PortInUse 8080)) { $OK } else { $WARN })
Write-Host "    5173 (前端): $((-not (Test-PortInUse 5173)) ? '✓ 已释放' : '⚠ 仍占用')" -ForegroundColor $(if (-not (Test-PortInUse 5173)) { $OK } else { $WARN })
Write-Host "    3306 (数据库): $((-not (Test-PortInUse 3306)) ? '✓ 已释放' : '⚠ 仍占用')" -ForegroundColor $(if (-not (Test-PortInUse 3306)) { $OK } else { $WARN })
Write-Host ""
Write-Host "  重新启动请运行: .\scripts\start-all.ps1" -ForegroundColor $INFO
Write-Host ""

# 保持窗口打开
if (-not $MyInvocation.ExpectingInput) {
    Write-Host "按 Enter 键关闭此窗口..." -ForegroundColor $INFO
    Read-Host
}
