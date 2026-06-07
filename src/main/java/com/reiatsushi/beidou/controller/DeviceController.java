package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.Device;
import com.reiatsushi.beidou.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/device") // 接口前缀
@CrossOrigin // 允许跨域 (重要！否则Vue访问会报错)
public class DeviceController {

    @Autowired
    private DeviceService deviceService;

    // 接口：获取设备列表
    // 地址：http://localhost:8080/api/device/list
    @GetMapping("/list")
    public Result<List<Device>> list() {
        List<Device> list = deviceService.getList();
        return Result.success(list);
    }

    // 接口：添加设备
    // 地址：http://localhost:8080/api/device/add
    @PostMapping("/add")
    public Result<String> add(@RequestBody Device device) {
        try {
            deviceService.addDevice(device);
            return Result.success("添加成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
