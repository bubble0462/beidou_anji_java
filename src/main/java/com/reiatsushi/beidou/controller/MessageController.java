package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.Message;
import com.reiatsushi.beidou.mapper.MessageMapper;
import com.reiatsushi.beidou.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/message")
@CrossOrigin
public class MessageController {

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private MessageService messageService;

    // 🌟 核心修复1：前端每3秒轮询的获取消息列表接口
    @GetMapping("/list")
    public Result<List<Message>> list(String deviceId, Integer direction) {
        List<Message> list = messageMapper.selectListByDeviceIdAndDirection(deviceId, direction);
        return Result.success(list);
    }

    // 前端点击"发送报文"时调用的接口
    @PostMapping("/send")
    public Result<String> send(@RequestBody Message message) {
        try {
            messageService.sendMessageToMarine(message.getDeviceId(), message.getContent());
            return Result.success("消息已加入发射队列");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}