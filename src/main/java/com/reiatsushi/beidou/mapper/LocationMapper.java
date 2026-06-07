package com.reiatsushi.beidou.mapper;

import com.reiatsushi.beidou.entity.LocationLog;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface LocationMapper {
    // 插入位置记录
    int insert(LocationLog log);

    // 查询某设备的最新一条位置
    LocationLog selectLatest(String deviceId);

    List<LocationLog> selectHistory(String deviceId);
}

