-- ============================================================
-- ⚠️ 注意：此文件已废弃，请使用 db/init.sql
--
-- 新的初始化脚本位置：beidou/beidou/db/init.sql
-- 执行方式：mysql -u root -p < db/init.sql
--
-- 特性：
--   - 可重复执行（IF NOT EXISTS），不破坏已有数据
--   - 包含 CREATE DATABASE
--   - 包含所有 6 张业务表 + 默认 admin 账号
--   - 统一的 utf8mb4 字符集
--
-- 如需旧数据迁移，请手动导出后再导入。
-- ============================================================

SOURCE db/init.sql;

-- 以下内容为旧版，已废弃保留仅作参考 --

-- ===============================================
--          报警记录表 (t_alarm)
-- ===============================================
CREATE TABLE `t_alarm` (
                           `id` bigint(20) NOT NULL AUTO_INCREMENT,
                           `device_id` varchar(64) NOT NULL COMMENT '触发报警的设备卡号',
                           `alarm_type` varchar(50) NOT NULL COMMENT '报警类型: "enter_fence", "exit_fence"',
                           `fence_id` bigint(20) DEFAULT NULL COMMENT '关联的围栏ID',
                           `lat` double DEFAULT NULL COMMENT '报警时的纬度',
                           `lng` double DEFAULT NULL COMMENT '报警时的经度',
                           `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '报警时间',
                           PRIMARY KEY (`id`),
                           KEY `idx_device_time` (`device_id`,`create_time`)
) ENGINE=InnoDB COMMENT='设备报警记录表';

-- ===============================================
--         北斗短报文收发记录表 (t_message)
-- ===============================================
CREATE TABLE `t_message` (
                             `id` bigint(20) NOT NULL AUTO_INCREMENT,
                             `device_id` varchar(64) NOT NULL COMMENT '关联的设备卡号',
                             `direction` tinyint(4) NOT NULL COMMENT '1: 上行(海上->岸端), 2: 下行(岸端->海上)',
                             `content` varchar(500) NOT NULL COMMENT '报文内容 (解码后的纯文本)',
                             `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
                             PRIMARY KEY (`id`),
                             KEY `idx_device_time` (`device_id`,`create_time`)
) ENGINE=InnoDB COMMENT='北斗短报文记录表';


create table sys_user
(
    id          bigint auto_increment
        primary key,
    username    varchar(50)                        not null,
    password    varchar(100)                       not null comment '加密后的密码',
    nickname    varchar(50)                        null,
    create_time datetime default CURRENT_TIMESTAMP null,
    constraint uk_username
        unique (username)
)
    comment '后台管理员表';

create table t_device
(
    id               bigint auto_increment
        primary key,
    device_id        varchar(64)   not null comment '北斗卡号/设备唯一标识',
    name             varchar(64)   null comment '设备名称(如: 1号手持机)',
    owner            varchar(32)   null comment '持机人姓名',
    phone            varchar(20)   null comment '联系电话',
    status           int default 0 null comment '在线状态: 0离线, 1在线',
    last_active_time datetime      null comment '最后活跃时间(心跳包时间)',
    constraint uk_id
        unique (device_id)
)
    comment '北斗手持终端设备表';

create table t_fence
(
    id          bigint auto_increment
        primary key,
    device_id   varchar(64)          not null comment '关联的北斗卡号',
    name        varchar(64)          null comment '围栏名称',
    type        tinyint              not null comment '类型: 1圆形, 2多边形',
    center_lat  double               null comment '圆心纬度',
    center_lng  double               null comment '圆心经度',
    radius      double               null comment '半径(米)',
    points_json text                 null comment '多边形顶点JSON: [{"lat":.., "lng":..}, ...]',
    sync_status tinyint    default 0 null comment '0:待同步, 1:已同步到STM32, 2:同步失败',
    is_enable   tinyint(1) default 1 null comment '围栏开关'
)
    comment '电子围栏规则表';

create table t_location_log
(
    id          bigint auto_increment
        primary key,
    device_id   varchar(64)                        not null,
    lat         double                             not null comment '纬度(WGS84)',
    lng         double                             not null comment '经度(WGS84)',
    speed       float                              null comment '速度(km/h)',
    battery     int                                null comment '电量百分比(STM32采集)',
    create_time datetime default CURRENT_TIMESTAMP null comment '上报时间'
)
    comment '位置历史记录表';

create index idx_imei_time
    on t_location_log (device_id, create_time);
-- TODO:
-- 以下为旧的数据库表 不一定能用

create table t_alarm
(
    id          bigint auto_increment
        primary key,
    device_id   varchar(64)                          not null,
    alarm_type  tinyint                              not null comment '1:出围栏, 2:进围栏, 3:低电量',
    content     varchar(255)                         null comment '报警详情',
    lat         double                               null comment '报警时的纬度',
    lng         double                               null comment '报警时的经度',
    is_read     tinyint(1) default 0                 null comment '管理员是否已读',
    create_time datetime   default CURRENT_TIMESTAMP null
)
    comment '设备报警记录表';

create table t_message
(
    id          bigint auto_increment
        primary key,
    device_id   varchar(64)                        not null,
    direction   tinyint                            not null comment '1: 上行(设备->中心), 2: 下行(中心->设备)',
    content     varchar(500)                       not null comment '报文内容',
    status      tinyint  default 0                 null comment '状态: 0发送中, 1发送成功/已读, 2失败',
    create_time datetime default CURRENT_TIMESTAMP null
)
    comment '北斗短报文记录表';

ALTER TABLE `t_fence`
    ADD UNIQUE INDEX `uk_device_name` (`device_id`, `name`);
