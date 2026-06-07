-- ============================================================
-- 北斗工程岸基端 — 数据库初始化脚本
-- 适用：MariaDB 10.5+ / MySQL 8.0+
-- 特性：可重复执行（IF NOT EXISTS），不破坏已有数据
-- 执行：mysql -u root -p < db/init.sql
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 1. 创建数据库
-- ============================================================
CREATE DATABASE IF NOT EXISTS `beidou_nav`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `beidou_nav`;

-- ============================================================
-- 2. 管理员表
-- ============================================================
CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username`    varchar(50)  NOT NULL COMMENT '登录账号',
    `password`    varchar(100) NOT NULL COMMENT '登录密码',
    `nickname`    varchar(50)  NULL COMMENT '昵称',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='后台管理员表';

-- ============================================================
-- 3. 北斗手持终端设备表
-- ============================================================
CREATE TABLE IF NOT EXISTS `t_device` (
    `id`               bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `device_id`        varchar(64)  NOT NULL COMMENT '北斗卡号/设备唯一标识',
    `name`             varchar(64)  NULL COMMENT '设备名称(如: 1号手持机)',
    `owner`            varchar(32)  NULL COMMENT '持机人姓名',
    `phone`            varchar(20)  NULL COMMENT '联系电话',
    `status`           int(11)      DEFAULT 0 COMMENT '在线状态: 0离线, 1在线',
    `last_active_time` datetime     NULL COMMENT '最后活跃时间(心跳包时间)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_device_id` (`device_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='北斗手持终端设备表';

-- ============================================================
-- 4. 电子围栏规则表
-- ============================================================
CREATE TABLE IF NOT EXISTS `t_fence` (
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `device_id`   varchar(64)  NOT NULL COMMENT '关联的北斗卡号',
    `name`        varchar(64)  NULL COMMENT '围栏名称',
    `type`        tinyint(4)   NOT NULL COMMENT '类型: 1圆形, 2多边形',
    `center_lat`  double       NULL COMMENT '圆心纬度',
    `center_lng`  double       NULL COMMENT '圆心经度',
    `radius`      double       NULL COMMENT '半径(米)',
    `points_json` text         NULL COMMENT '多边形顶点JSON: [{"lat":.., "lng":..}, ...]',
    `sync_status` tinyint(4)   DEFAULT 0 COMMENT '同步状态: 0待同步, 1已同步到STM32, 2同步失败',
    `is_enable`   tinyint(1)   DEFAULT 1 COMMENT '围栏开关: 0禁用, 1启用',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_device_name` (`device_id`, `name`),
    KEY `idx_device_id` (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='电子围栏规则表';

-- ============================================================
-- 5. 设备报警记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `t_alarm` (
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `device_id`   varchar(64)  NOT NULL COMMENT '触发报警的设备卡号',
    `alarm_type`  varchar(50)  NOT NULL COMMENT '报警类型: enter_fence, exit_fence 等',
    `fence_id`    bigint(20)   NULL COMMENT '关联的围栏ID',
    `lat`         double       NULL COMMENT '报警时的纬度',
    `lng`         double       NULL COMMENT '报警时的经度',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '报警时间',
    PRIMARY KEY (`id`),
    KEY `idx_device_time` (`device_id`, `create_time`),
    KEY `idx_fence_id` (`fence_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备报警记录表';

-- ============================================================
-- 6. 位置历史记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `t_location_log` (
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `device_id`   varchar(64)  NOT NULL COMMENT '设备卡号',
    `lat`         double       NOT NULL COMMENT '纬度(WGS84)',
    `lng`         double       NOT NULL COMMENT '经度(WGS84)',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '上报时间',
    PRIMARY KEY (`id`),
    KEY `idx_device_time` (`device_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='位置历史记录表';

-- ============================================================
-- 7. 北斗短报文记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `t_message` (
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `device_id`   varchar(64)  NOT NULL COMMENT '关联的设备卡号',
    `direction`   tinyint(4)   NOT NULL COMMENT '1: 上行(海上->岸端), 2: 下行(岸端->海上)',
    `content`     varchar(500) NOT NULL COMMENT '报文内容(解码后的纯文本)',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '收发时间',
    PRIMARY KEY (`id`),
    KEY `idx_device_time` (`device_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='北斗短报文记录表';

-- ============================================================
-- 8. 插入默认管理员账号
-- 密码: 123456 (兼容明文和 BCrypt 哈希，LoginController 会自动识别)
--
-- 迁移到 BCrypt 哈希：
--   1. 登录后调用 POST /api/user/hash?password=123456 获取哈希值
--   2. 执行 SQL 更新：UPDATE sys_user SET password='[哈希值]' WHERE username='admin';
-- ============================================================
INSERT IGNORE INTO `sys_user` (`username`, `password`, `nickname`)
VALUES ('admin', '123456', '管理员');

SET FOREIGN_KEY_CHECKS = 1;
