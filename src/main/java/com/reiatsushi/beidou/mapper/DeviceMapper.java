package com.reiatsushi.beidou.mapper;

import com.reiatsushi.beidou.entity.Device;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper // 告诉SpringBoot这是一个操作数据库的接口
public interface DeviceMapper {

    // 1. 查询所有设备
    List<Device> selectAll();

    // 2. 根据卡号查询设备
    Device selectByDeviceId(@Param("deviceId") String deviceId);

    // 3. 新增设备
    int insert(Device device);

    // 4. 更新设备状态
    int updateStatus(@Param("deviceId") String deviceId, @Param("status") Integer status);
}
