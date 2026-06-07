package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.GatewayStatus;
import com.reiatsushi.beidou.serial.SerialPortService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/gateway")
@CrossOrigin
public class GatewayController {

    @Autowired
    private GatewayStatus gatewayStatus;

    @Autowired
    private SerialPortService serialPortService;

    /**
     * 获取岸端基站完整状态（含串口连接信息）
     */
    @GetMapping("/status")
    public Result<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();

        // 北斗模块状态
        status.put("localCardId", gatewayStatus.getLocalCardId());
        status.put("signalLevel", gatewayStatus.getSignalLevel());
        status.put("allowSend", gatewayStatus.isAllowSend());
        status.put("lastUpdateTime", gatewayStatus.getLastUpdateTime());

        // 串口连接状态（Task 4 新增）
        status.put("serialStatus", gatewayStatus.getSerialStatus());
        status.put("serialPortName", gatewayStatus.getSerialPortName());
        status.put("serialEnabled", gatewayStatus.isSerialEnabled());
        status.put("serialErrorMsg", gatewayStatus.getSerialErrorMsg());
        status.put("reconnectAttempts", gatewayStatus.getReconnectAttempts());
        status.put("maxReconnectAttempts", GatewayStatus.MAX_RECONNECT_ATTEMPTS);

        return Result.success(status);
    }

    /**
     * 设置岸端发送权限
     */
    @PostMapping("/setSendPermission")
    public Result<String> setSendPermission(boolean allowSend) {
        gatewayStatus.setAllowSend(allowSend);
        return Result.success(allowSend ? "已开启发送权限" : "已关闭发送权限");
    }

    /**
     * 远程重启岸端基站
     */
    @PostMapping("/reboot")
    public Result<String> rebootGateway() {
        if (!serialPortService.isPortOpen()) {
            return Result.error("串口未连接，无法发送重启指令");
        }
        serialPortService.sendRebootCommand();
        return Result.success("重启指令已发送");
    }

    /**
     * 手动触发串口重连
     */
    @PostMapping("/serial/reconnect")
    public Result<String> reconnectSerial() {
        if (!gatewayStatus.isSerialEnabled()) {
            return Result.error("串口功能已禁用");
        }
        boolean success = serialPortService.openPort();
        if (success) {
            return Result.success("串口重连成功");
        } else {
            return Result.error("串口重连失败: " + gatewayStatus.getSerialErrorMsg());
        }
    }
}
