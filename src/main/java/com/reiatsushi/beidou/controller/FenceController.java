package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.Fence;
import com.reiatsushi.beidou.mapper.FenceMapper;
import com.reiatsushi.beidou.serial.SerialPortService;
import com.reiatsushi.beidou.service.FenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/fence")
@CrossOrigin
public class FenceController {

    @Autowired
    private FenceMapper fenceMapper;

    // ★★★ 注入串口服务 ★★★
    @Autowired
    private SerialPortService serialPortService;

    // 🌟 新增一个 Service 层的注入
    @Autowired
    private FenceService fenceService; // 我们下面会创建这个 Service

    // 接口：获取当前围栏
    // URL: http://localhost:8080/api/fence/info?deviceId=BD8888
    // 原来的 info 接口
    @GetMapping("/info")
    public Result<List<Fence>> info(String deviceId) {
        // 以前是 selectByDeviceId 返回单个对象
        // 现在改成返回 List<Fence>
        // 对应的 Mapper 也要改成返回 List
        List<Fence> list = fenceMapper.selectListByDeviceId(deviceId);
        return Result.success(list);
    }

    // 接口：设置圆形围栏 (Web端地图画圈后调用)
    // URL: http://localhost:8080/api/fence/set
    @PostMapping("/set")
    public Result<String> set(@RequestBody Fence fence) {
        try {
            // ❌ fenceMapper.deleteByDeviceId(fence.getDeviceId()); <--- 彻底删掉这行！允许添加多个！
            fence.setSyncStatus(0);
            fenceMapper.insert(fence);

            log.info(">>> 准备下发新围栏给STM32: ID={}, 设备={}", fence.getId(), fence.getDeviceId());
            serialPortService.sendFenceToSTM32(fence);

            return Result.success("围栏指令已下发");

        } catch (Exception e) {
            // 🌟 核心：捕获唯一键冲突异常
            if (e.getCause() instanceof java.sql.SQLIntegrityConstraintViolationException) {
                return Result.error("围栏名称 '"+ fence.getName() +"' 已存在，请勿重复添加！");
            }
            log.error("设置围栏失败: ", e);
            return Result.error("服务器内部错误，请联系管理员");
        }
    }
    // 接口：根据围栏 ID 删除围栏
// URL: http://localhost:8080/api/fence/delete?id=38
    @PostMapping("/delete")
    public Result<String> deleteFence(@RequestParam("id") Long id) {
        try {
            fenceService.deleteFence(id);
            return Result.success("围栏删除成功");
        } catch (Exception e) {
            log.error("删除围栏失败: ", e);
            return Result.error("删除失败，请联系管理员");
        }
    }
}
