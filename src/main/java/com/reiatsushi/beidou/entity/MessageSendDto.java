package com.reiatsushi.beidou.entity;

import lombok.Data;

@Data
public class MessageSendDto {
    private String deviceId;
    private String content;
}
