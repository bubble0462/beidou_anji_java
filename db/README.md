# 数据库初始化说明

## 文件清单

| 文件 | 说明 |
|------|------|
| `init.sql` | **主初始化脚本**，包含建库、建表、索引、默认账号 |
| `data.sql` | 已废弃，保留旧内容仅作参考，内部指向 `init.sql` |

## 快速使用

### 首次初始化（空数据库）

```bash
# 进入后端目录
cd beidou/beidou

# 执行初始化（输入 root 密码）
mysql -u root -p < db/init.sql
```

### 重复执行（已有数据）

`init.sql` 使用 `IF NOT EXISTS` 和 `INSERT IGNORE`，**不会破坏已有数据**，可安全重复执行。

```bash
mysql -u root -p < db/init.sql
```

### 单独创建数据库

```sql
CREATE DATABASE IF NOT EXISTS beidou_nav
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
```

## 表结构

| 表名 | 说明 | 核心字段 |
|------|------|----------|
| `sys_user` | 管理员表 | username, password, nickname |
| `t_device` | 北斗终端设备 | device_id(北斗卡号), name, status |
| `t_fence` | 电子围栏规则 | device_id, type(圆形/多边形), points_json |
| `t_alarm` | 设备报警记录 | device_id, alarm_type, fence_id, lat, lng |
| `t_location_log` | 位置历史记录 | device_id, lat, lng, create_time |
| `t_message` | 短报文记录 | device_id, direction(上/下行), content |

## 默认账号

| 账号 | 密码 | 说明 |
|------|------|------|
| admin | 123456 | 管理员（后续 Task 6 会改为哈希存储） |

## 字符集

统一使用 `utf8mb4`，支持中文和 emoji（如有需要）。

## 注意事项

1. **必须先创建数据库再启动后端**，否则 Spring Boot 会因连接失败而无法启动。
2. **串口设备独占**：同一时间只能有一个进程打开 COM25，启动新实例前确保旧进程已停止。
3. **数据迁移**：如需保留旧数据，请先用 `mysqldump` 导出，初始化后再导入。
