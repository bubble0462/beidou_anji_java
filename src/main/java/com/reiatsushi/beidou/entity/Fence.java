package com.reiatsushi.beidou.entity;

import lombok.Data;

@Data
public class Fence {
    private Long id;
    private String deviceId;    // 关联的北斗卡号
    private String name;        // 围栏名称
    private Integer type;       // 1:圆形, 2:多边形

    // 圆形专用
    private Double centerLat;   // 圆心纬度
    private Double centerLng;   // 圆心经度
    private Double radius;      // 半径(米)

    // 多边形专用 (存JSON字符串)
    private String pointsJson;

    // 同步状态 (0:未同步 1:已同步)
    private Integer syncStatus;
    private Integer isEnable;   // 1启用 0禁用
}
