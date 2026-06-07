# 北斗工程岸基端 — 本地启动与部署说明

> 适用场景：开发调试、现场电脑部署
> 不适用：云服务器部署（串口设备必须在现场）

## 环境要求

| 组件 | 版本 | 检查命令 |
|------|------|----------|
| JDK | 17+ | `java -version` |
| Maven | 3.8+（或 IDEA 内置） | `mvn -version` |
| Node.js | 20.19+ 或 22.12+ | `node -v` |
| MariaDB / MySQL | 8.0+ | `mysql --version` |
| 串口设备 | COM25 | 设备管理器 |

## 目录结构说明

```
beidou_web/                 # 项目根目录（本说明所在目录的上一级）
├── beidou/beidou/         # 后端 Spring Boot（端口 8080）
├── beidou-vue/beidou-vue/ # 前端 Vue（开发端口 5173）
└── scripts/               # 启动/停止脚本（本目录）
```

## 快速启动（推荐）

使用 PowerShell 一键脚本（需管理员权限）：

```powershell
# 启动全部服务
.\scripts\start-all.ps1

# 停止全部服务
.\scripts\stop-all.ps1
```

## 手动启动顺序

**必须严格按顺序启动，否则后端会因数据库未就绪而失败。**

### 1. 启动 MariaDB

```powershell
# 如果 MariaDB 已安装为 Windows 服务
net start MariaDB

# 或使用 XAMPP/WAMP 控制面板启动 MySQL
```

验证：
```powershell
# 连接测试（密码默认为 123456）
mysql -u root -p -e "SELECT 1;"
```

### 2. 初始化数据库（首次运行）

```powershell
cd beidou/beidou
mysql -u root -p beidou_nav < data.sql
```

> 如果数据库 `beidou_nav` 不存在，先创建：
> ```sql
> CREATE DATABASE beidou_nav CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
> ```

### 3. 启动后端

方式一：IDEA 运行（推荐开发调试）
- 打开 `beidou/beidou` 目录
- 运行 `BeidouApplication.java`
- 或点击 Maven 面板 → `spring-boot:run`

方式二：命令行
```powershell
cd beidou/beidou

# 编译并运行
mvn spring-boot:run

# 或先打包再运行
mvn clean package
java -jar target/beidou-0.0.1-SNAPSHOT.jar
```

验证后端启动成功：
```powershell
curl http://localhost:8080/api/device/list
# 预期返回：未登录错误或无设备空列表（均为正常）
```

### 4. 启动前端

```powershell
cd beidou-vue/beidou-vue
npm install        # 首次运行
npm run dev
```

验证：浏览器访问 http://localhost:5173，显示登录页即为成功。

### 5. 验证串口（可选，需硬件连接）

确保 STM32 设备已连接至 COM25，后端日志应输出串口打开成功和心跳帧。

---

## 停止顺序

```powershell
# 1. 停止前端（按 Ctrl+C 关闭终端）

# 2. 停止后端（按 Ctrl+C 或关闭 IDEA）

# 3. 停止数据库
net stop MariaDB
```

---

## 端口与占用排查

| 服务 | 端口 | 排查命令 |
|------|------|----------|
| MariaDB | 3306 | `netstat -ano \| findstr 3306` |
| 后端 | 8080 | `netstat -ano \| findstr 8080` |
| 前端 dev | 5173 | `netstat -ano \| findstr 5173` |
| 串口 | COM25 | 设备管理器 → 端口(COM 和 LPT) |

**强制释放端口（谨慎使用）：**
```powershell
# 找到占用 8080 的 PID
netstat -ano | findstr :8080
# 结束进程（替换 <PID>）
taskkill /PID <PID> /F
```

---

## 常见问题

### Q1: 后端启动报错 "Communications link failure"
- **原因**：MariaDB 未启动或端口不对
- **解决**：先执行 `net start MariaDB`，确认 3306 端口监听中

### Q2: 后端启动报错 "No suitable device found" 或串口异常
- **原因**：COM25 被占用或设备未连接
- **解决**：
  1. 检查设备管理器是否有 COM25
  2. 关闭其他占用 COM25 的程序（如串口助手）
  3. 临时关闭串口：修改 `application.yml` 中 `project.serial.enable: false`

### Q3: 前端 `npm install` 报错或卡住
- **原因**：网络问题或 Node 版本不匹配
- **解决**：
  1. 检查 `node -v` 是否符合 `^20.19.0 || >=22.12.0`
  2. 使用国内镜像：`npm config set registry https://registry.npmmirror.com`
  3. 删除 `node_modules` 重试：`rm -rf node_modules && npm install`

### Q4: 登录页显示但无法登录
- **原因**：数据库未初始化或账号不对
- **解决**：确认已执行 `data.sql`，默认账号 `admin / 123456`

### Q5: 地图不显示或瓦片加载失败
- **原因**：网络无法访问地图瓦片服务
- **解决**：检查浏览器开发者工具 Network 面板，确认能访问外网

---

## 部署场景说明

| 场景 | 后端位置 | 前端位置 | 数据库 | 备注 |
|------|----------|----------|--------|------|
| 本机开发 | localhost:8080 | localhost:5173 | localhost:3306 | 日常开发 |
| 现场电脑 | 现场机 IP:8080 | 现场机 IP:5173 | 现场机:3306 | 需 COM25 可用 |
| 域名/Nginx | 内网 IP:8080 | Nginx 80/443 | 内网 IP:3306 | 后端必须能访问 COM25 |

> ⚠️ **重要**：串口设备（COM25）必须在后端物理机上。如果域名部署到云服务器，而后端在云上无法访问本地 COM25，则串口功能不可用。此时后端必须运行在现场能连接 COM25 的电脑上。

---

## 默认账号

| 账号 | 密码 | 角色 |
|------|------|------|
| admin | 123456 | 管理员 |

---

## 技术栈

- **后端**：Spring Boot 3.x + MyBatis + MariaDB + jSerialComm
- **前端**：Vue 3 + Vite + Element Plus + Leaflet
- **构建工具**：Maven（后端）/ Vite（前端）
- **JDK**：17（Temurin 推荐）
