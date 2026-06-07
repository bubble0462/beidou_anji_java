package com.reiatsushi.beidou.mapper;

import com.reiatsushi.beidou.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface MessageMapper {
    // 插入一条新的消息记录
    int insert(Message message);

    // 根据设备ID和方向查询消息列表
    List<Message> selectListByDeviceIdAndDirection(@Param("deviceId") String deviceId, @Param("direction") Integer direction);
}