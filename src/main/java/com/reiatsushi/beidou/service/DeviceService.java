package com.reiatsushi.beidou.service;

import com.reiatsushi.beidou.entity.Device;

import java.util.List;

public interface DeviceService {
    // 获取列表
    List<Device> getList();

    // 添加设备
    boolean addDevice(Device device);
}

