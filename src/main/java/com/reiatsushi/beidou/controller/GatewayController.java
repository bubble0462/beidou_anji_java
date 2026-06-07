package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.GatewayStatus;
import com.reiatsushi.beidou.serial.SerialPortService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gateway")
@CrossOrigin
public class GatewayController {

    @Autowired
    private GatewayStatus gatewayStatus;

    // 🌟 注入串口服务
    @Autowired
    private SerialPortService serialPortService;

    // 获取岸端基站状态
    @GetMapping("/status")
    public Result<GatewayStatus> getStatus() {
        return Result.success(gatewayStatus);
    }

    // 设置岸端发送权限
    @PostMapping("/setSendPermission")
    public Result<String> setSendPermission(boolean allowSend) {
        gatewayStatus.setAllowSend(allowSend);
        return Result.success(allowSend ? "已开启发送权限" : "已关闭发送权限");
    }

    // 🌟 新增：远程重启岸端基站
    @PostMapping("/reboot")
    public Result<String> rebootGateway() {
        serialPortService.sendRebootCommand();
        return Result.success("重启指令已发送");
    }
}