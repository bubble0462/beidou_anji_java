package com.reiatsushi.beidou.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "project.serial")
public class SerialPortConfig {
    private boolean enable;   // 是否启用串口
    private String portName;  // 端口名，如 COM3
    private int baudRate;     // 波特率
    private int dataBits;
    private int stopBits;
    private int parity;
}
