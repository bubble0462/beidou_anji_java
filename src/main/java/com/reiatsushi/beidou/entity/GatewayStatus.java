package com.reiatsushi.beidou.entity;

import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 岸端网关状态
 * 全局单例，反映当前串口连接和北斗模块状态
 */
@Data
@Component
public class GatewayStatus {

    // ========== 北斗模块状态 ==========
    private String localCardId = "获取中...";   // 岸端卡号
    private String signalLevel = "未知";        // 信号状态 (bad/weak/good/very good)
    private boolean allowSend = true;           // 允许向外发送的开关
    private String lastUpdateTime = "";         // 最后更新时间

    // ========== 串口连接状态（Task 4 新增） ==========
    /** 串口连接状态: CONNECTED, DISCONNECTED, ERROR, DISABLED */
    private String serialStatus = "DISCONNECTED";

    /** 串口错误信息（当状态为 ERROR 时） */
    private String serialErrorMsg = "";

    /** 串口端口名 */
    private String serialPortName = "";

    /** 已尝试重连次数 */
    private int reconnectAttempts = 0;

    /** 最大重连次数 */
    public static final int MAX_RECONNECT_ATTEMPTS = 5;

    /** 是否启用串口 */
    private boolean serialEnabled = true;
}
