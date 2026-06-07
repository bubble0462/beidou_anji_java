package com.reiatsushi.beidou.entity;

import org.springframework.stereotype.Component;
import lombok.Data;

@Data
@Component // 交给 Spring 管理，全局单例
public class GatewayStatus {
    private String localCardId = "获取中..."; // 岸端卡号
    private String signalLevel = "未知";      // 信号状态 (bad/weak/good/very good)
    private boolean allowSend = true;         // 允许向外发送的开关
    private String lastUpdateTime = "";       // 最后更新时间
}