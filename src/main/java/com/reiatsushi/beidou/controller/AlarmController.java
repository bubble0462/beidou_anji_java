package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.FenceAlarm;
import com.reiatsushi.beidou.mapper.AlarmMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/alarm")
@CrossOrigin
public class AlarmController {

    @Autowired
    private AlarmMapper alarmMapper;

    // 🌟 核心修复2：前端每3秒轮询的获取报警记录接口
    @GetMapping("/list")
    public Result<List<FenceAlarm>> list(String deviceId) {
        List<FenceAlarm> list = alarmMapper.selectListByDeviceId(deviceId);
        return Result.success(list);
    }
}