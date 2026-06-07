package com.reiatsushi.beidou.mapper;


import com.reiatsushi.beidou.entity.Fence;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FenceMapper {
    // 1. 根据设备ID查围栏 (APP/Web端展示用)
    Fence selectByDeviceId(@Param("deviceId") String deviceId);

    // 2. 新增/更新围栏 (先删后加，简化逻辑)
    int deleteByDeviceId(@Param("deviceId") String deviceId);
    int insert(Fence fence);

    // 3. 更新同步状态 (STM32回复收到后，调用这个)
    int updateSyncStatus(@Param("id") Long id, @Param("status") Integer status);

    // 4. 查询指定设备下的所有围栏 (APP/Web端展示用)
    List<Fence> selectListByDeviceId(String deviceId);

    List<Fence> selectAll();
    // 🌟 新增：根据主键 ID 删除围栏
    int deleteById(@Param("id") Long id);
    // 🌟 新增：重置所有围栏的同步状态
    int resetAllSyncStatus();

}

