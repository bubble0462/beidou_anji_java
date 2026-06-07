package com.reiatsushi.beidou.entity;

import lombok.Data;

import java.util.Date;

@Data
public class LocationLog {
    private Long id;
    private String deviceId;
    private Double lat; // 纬度
    private Double lng; // 经度
    private Date createTime;
}

