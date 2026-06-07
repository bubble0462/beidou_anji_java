package com.reiatsushi.beidou.entity;

import lombok.Data;

import java.util.Date;

@Data
public class Device {
    private Long id;            // 数据库ID
    private String deviceId;    // 北斗卡号 (修改后的列名)
    private String name;        // 设备名称
    private String owner;       // 持机人
    private String phone;       // 电话
    private Integer status;     // 0离线 1在线
    private Date lastActiveTime;// 最后活跃时间
}
