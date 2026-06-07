package com.reiatsushi.beidou.entity;

import lombok.Data;
import java.util.Date;

@Data
public class Message {
    private Long id;
    private String deviceId;
    private Integer direction; // 1: 上行, 2: 下行
    private String content;
    private Date createTime;
}