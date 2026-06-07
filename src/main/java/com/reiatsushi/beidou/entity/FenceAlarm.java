package com.reiatsushi.beidou.entity;

import lombok.Data;
import java.util.Date;

@Data
public class FenceAlarm {
    private Long id;
    private Long fenceId;
    private String deviceId;
    private String alarmType;   // 例如: "out_of_fence"
    private Double lat;         // 报警时的坐标
    private Double lng;
    private Date alarmTime;
    //用于接收连表查询返回的围栏名称
    private String fenceName;
}