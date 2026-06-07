package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.LocationLog;
import com.reiatsushi.beidou.mapper.LocationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/location")
@CrossOrigin
public class LocationController {

    @Autowired
    private LocationMapper locationMapper; // 偷懒直接调Mapper，毕设可以这样写

    // 接口：模拟设备上报位置
    // URL: http://localhost:8080/api/location/upload
    // JSON: {"deviceId":"BD8888", "lat":39.9, "lng":116.4}
    @PostMapping("/upload")
    public Result<String> upload(@RequestBody LocationLog log) {
        locationMapper.insert(log);
        return Result.success("上报成功");
    }

    // 接口：获取最新位置 (给前端地图用)
    // URL: http://localhost:8080/api/location/latest?deviceId=BD8888
    @GetMapping("/latest")
    public Result<LocationLog> getLatest(String deviceId) {
        LocationLog log = locationMapper.selectLatest(deviceId);
        return Result.success(log);
    }

    // 🌟 新增接口：获取历史轨迹点列表 (给前端地图画线用)
    // URL: http://localhost:8080/api/location/history?deviceId=BD8888
    @GetMapping("/history")
    public Result<List<LocationLog>> getHistory(String deviceId) {
        // 去数据库查询该设备所有的轨迹点，按时间正序排列（从小到大，线才能从旧到新画过去）
        List<LocationLog> list = locationMapper.selectHistory(deviceId);
        return Result.success(list);
    }
}

