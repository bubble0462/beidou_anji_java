package com.reiatsushi.beidou.service.impl;

import com.reiatsushi.beidou.mapper.FenceMapper;
import com.reiatsushi.beidou.serial.SerialPortService;
import com.reiatsushi.beidou.service.FenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class FenceServiceImpl implements FenceService {

    @Autowired
    private FenceMapper fenceMapper;

    @Autowired
    private SerialPortService serialPortService;

    @Override
    public void deleteFence(Long id) {
        // 1. 先从数据库删除，确保业务数据正确
        int affectedRows = fenceMapper.deleteById(id);

        if (affectedRows > 0) {
            // 2. 只有数据库删除成功了，才通知 STM32 去清理内存
            serialPortService.sendDeleteFenceCommand(id);
        } else {
            throw new RuntimeException("数据库中未找到ID为 " + id + " 的围栏");
        }
    }
}