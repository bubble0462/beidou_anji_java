package com.reiatsushi.beidou.mapper;

import com.reiatsushi.beidou.entity.FenceAlarm;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface AlarmMapper {
    // 插入一条新的报警记录
    int insert(FenceAlarm alarm);

    // 根据设备ID查询其所有的报警记录
    List<FenceAlarm> selectListByDeviceId(@Param("deviceId") String deviceId);
}