package com.reiatsushi.beidou.service.impl;


import com.reiatsushi.beidou.entity.Message;
import com.reiatsushi.beidou.mapper.FenceMapper;
import com.reiatsushi.beidou.mapper.MessageMapper;
import com.reiatsushi.beidou.serial.SerialPortService;
import com.reiatsushi.beidou.service.MessageService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class MessageServiceImpl implements MessageService {
    @Autowired
    private MessageMapper messageMapper;
    @Autowired
    private SerialPortService serialPortService;
    @Autowired
    private FenceMapper fenceMapper;

    @Override
    public void sendMessageToMarine(String deviceId, String content) {
        // 1. 记录到数据库
        Message msg = new Message();
        msg.setDeviceId(deviceId);
        msg.setDirection(2); // 2 = 下行
        msg.setContent(content);
        messageMapper.insert(msg);

        // 2. 调用串口服务，真正发出去
        serialPortService.sendMessageToMarine(deviceId, content);
    }

    // 🌟 新增：利用 @PostConstruct 注解，在服务启动时自动执行
    @PostConstruct
    public void resetFenceStatusOnStartup() {
        System.out.println(">>> [系统启动] 正在重置所有围栏的同步状态为“待同步”...");
        int count = fenceMapper.resetAllSyncStatus();
        System.out.println(">>> " + count + " 条围栏状态已重置。");
    }

}
