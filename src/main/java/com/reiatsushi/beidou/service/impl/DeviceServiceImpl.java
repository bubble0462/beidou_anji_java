package com.reiatsushi.beidou.service.impl;
import com.reiatsushi.beidou.entity.Device;
import com.reiatsushi.beidou.mapper.DeviceMapper;
import com.reiatsushi.beidou.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service // 标记这是业务逻辑层
public class DeviceServiceImpl implements DeviceService {

    @Autowired // 自动注入Mapper
    private DeviceMapper deviceMapper;

    @Override
    public List<Device> getList() {
        return deviceMapper.selectAll();
    }

    @Override
    public boolean addDevice(Device device) {
        // 先判断卡号是否存在
        Device exist = deviceMapper.selectByDeviceId(device.getDeviceId());
        if (exist != null) {
            throw new RuntimeException("设备卡号已存在！");
        }
        return deviceMapper.insert(device) > 0;
    }
}

