package com.reiatsushi.beidou.serial;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fazecast.jSerialComm.SerialPort;
import com.reiatsushi.beidou.config.SerialPortConfig;
import com.reiatsushi.beidou.entity.*;
import com.reiatsushi.beidou.mapper.AlarmMapper;
import com.reiatsushi.beidou.mapper.FenceMapper;
import com.reiatsushi.beidou.mapper.LocationMapper;
import com.reiatsushi.beidou.mapper.MessageMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
public class SerialPortService {
    @Autowired
    private SerialPortConfig config;

    @Autowired
    private LocationMapper locationMapper;
    @Autowired
    private GatewayStatus gatewayStatus;
    @Autowired
    private AlarmMapper alarmMapper;
    @Autowired
    private MessageMapper messageMapper;
    @Autowired
    private FenceMapper fenceMapper;

    private SerialPort comPort;
    private StringBuilder serialBuffer = new StringBuilder();

    @PostConstruct
    public void init() {
        if (!config.isEnable()) {
            log.warn("串口功能已禁用。");
            return;
        }

        try {
            comPort = SerialPort.getCommPort(config.getPortName());
            comPort.setBaudRate(config.getBaudRate());
            comPort.setParity(SerialPort.NO_PARITY);
            comPort.setNumDataBits(8);
            comPort.setNumStopBits(SerialPort.ONE_STOP_BIT);

            if (comPort.openPort()) {
                log.info("成功打开串口: {}, 波特率: {}", config.getPortName(), config.getBaudRate());
                startListening();
            } else {
                log.error("打开串口失败: {}", config.getPortName());
            }
        } catch (Exception e) {
            log.error("串口初始化异常: ", e);
        }
    }

    private List<JSONObject> generatePolygonFromCircle(double centerLat, double centerLng, double radiusMeters, int numPoints) {
        List<JSONObject> points = new ArrayList<>();
        double earthRadius = 6371000;

        for (int i = 0; i < numPoints; i++) {
            double angle = Math.toRadians((double) i / numPoints * 360.0);
            double latRad = Math.asin(Math.sin(Math.toRadians(centerLat)) * Math.cos(radiusMeters / earthRadius) +
                    Math.cos(Math.toRadians(centerLat)) * Math.sin(radiusMeters / earthRadius) * Math.cos(angle));
            double lngRad = Math.toRadians(centerLng) + Math.atan2(Math.sin(angle) * Math.sin(radiusMeters / earthRadius) * Math.cos(Math.toRadians(centerLat)),
                    Math.cos(radiusMeters / earthRadius) - Math.sin(Math.toRadians(centerLat)) * Math.sin(latRad));

            JSONObject point = new JSONObject();
            point.put("lat", Math.toDegrees(latRad));
            point.put("lng", Math.toDegrees(lngRad));
            points.add(point);
        }
        return points;
    }

    private void startListening() {
        comPort.addDataListener(new com.fazecast.jSerialComm.SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_AVAILABLE;
            }

            @Override
            public void serialEvent(com.fazecast.jSerialComm.SerialPortEvent event) {
                if (event.getEventType() != SerialPort.LISTENING_EVENT_DATA_AVAILABLE) return;

                byte[] newData = new byte[comPort.bytesAvailable()];
                comPort.readBytes(newData, newData.length);
                String chunk = new String(newData, StandardCharsets.UTF_8);

                serialBuffer.append(chunk);

                int newlineIndex;
                while ((newlineIndex = serialBuffer.indexOf("\n")) != -1) {
                    String completeFrame = serialBuffer.substring(0, newlineIndex).trim();
                    serialBuffer.delete(0, newlineIndex + 1);

                    if (!completeFrame.isEmpty()) {
                        if (completeFrame.startsWith("{")) {
                            log.debug("【串口完整帧】: {}", completeFrame);
                            handleReceivedJson(completeFrame);
                        } else {
                            log.debug("【串口丢弃的非JSON数据】: {}", completeFrame);
                        }
                    }
                }
            }
        });
    }
    private double convertNmeaToDecimal(double nmea) {
        if (nmea == 0) return 0.0;
        int degrees = (int) (nmea / 100); // 提取度
        double minutes = nmea - (degrees * 100.0); // 提取分
        return degrees + (minutes / 60.0); // 拼接
    }


    // 处理JSON的核心逻辑
    private void handleReceivedJson(String jsonString) {
        try {
            String cleanedJsonString = jsonString.replaceAll("[\\p{Cntrl}]", "");
            JSONObject data = JSON.parseObject(cleanedJsonString);

            if (data.containsKey("cmd")) {
                String cmd = data.getString("cmd");
                String deviceId = data.getString("deviceId");

                if (cmd == null) {
                    log.warn("收到的业务JSON中缺少 'cmd' 字段: {}", jsonString);
                    return;
                }
                switch (cmd) {
                    case "location": {
                        // 1. 获取 NMEA 格式的原始坐标
                        double rawLat = data.getDouble("lat");
                        double rawLng = data.getDouble("lng");

                        // 2. 🌟 转换为十进制坐标 (地图需要的格式)
                        double lat = convertNmeaToDecimal(rawLat);
                        double lng = convertNmeaToDecimal(rawLng);

                        LocationLog locLog = new LocationLog();
                        locLog.setDeviceId(deviceId);
                        locLog.setLat(lat);
                        locLog.setLng(lng);
                        locLog.setCreateTime(new Date());

                        locationMapper.insert(locLog);
                        log.info("📍 位置入库成功 | 设备: {}, 转换后真实坐标: {},{}", deviceId, lat, lng);
                        break;
                    }
                    case "alarm": {
                        String type = data.getString("type");
                        Long fenceId = data.getLong("fenceId");
                        Double alarmLat = data.getDouble("lat");
                        Double alarmLng = data.getDouble("lng");

                        FenceAlarm alarm = new FenceAlarm();
                        alarm.setDeviceId(deviceId);
                        alarm.setAlarmType(type);
                        alarm.setFenceId(fenceId);
                        alarm.setLat(alarmLat);
                        alarm.setLng(alarmLng);
                        alarm.setAlarmTime(new Date());
                        alarmMapper.insert(alarm);

                        if ("enter_fence".equals(type)) {
                            log.warn("🚨 驶入警告 | 设备: {} 驶入了围栏 {}", deviceId, fenceId);
                        } else {
                            log.warn("🚨 越界警告 | 设备: {} 驶出了围栏 {}", deviceId, fenceId);
                        }
                        break;
                    }
                    case "message": {
                        String content = data.getString("content");

                        Message msg = new Message();
                        msg.setDeviceId(deviceId);
                        msg.setDirection(1);
                        msg.setContent(content);
                        messageMapper.insert(msg);

                        log.info("✉️ 收到消息并入库 | 设备: {}, 内容: {}", deviceId, content);
                        break;
                    }
                    case "fence_ack": {
                        String status = data.getString("status");
                        Integer ackFenceId = data.getInteger("fenceId");

                        if ("success".equals(status)) {
                            log.info("✅ 收到 STM32 回执：电子围栏 (ID:{}) 已在设备端生效！", ackFenceId);
                            fenceMapper.updateSyncStatus(Long.valueOf(ackFenceId), 1);
                        } else {
                            String mymsg = data.getString("msg");
                            fenceMapper.updateSyncStatus(Long.valueOf(ackFenceId), 2);
                            log.error("❌ STM32 围栏 (ID:{}) 设置失败，原因: {}", ackFenceId, mymsg);
                        }
                        break;
                    }
                    case "send_ack": {
                        String status = data.getString("status");
                        String target = data.getString("target");
                        if ("submitted".equals(status)) {
                            log.info("✅ 报文已成功提交给 STM32，目标: {}", target);
                        } else {
                            log.error("❌ STM32 报文提交失败: {}", data.getString("msg"));
                        }
                        break;
                    }
                    // 🌟 STM32主动请求同步所有围栏
                    case "get_fences": {
                        log.info("🔄 收到STM32的围栏同步请求，开始下发...");
                        List<Fence> allFences = fenceMapper.selectAll();
                        for (Fence fence : allFences) {
                            sendFenceToSTM32(fence);
                            try { Thread.sleep(500); } catch (InterruptedException e) {}
                        }
                        log.info("✅ 所有围栏下发完毕，共 {} 条。", allFences.size());
                        break;
                    }
                    // ==========================================
                    // 🌟 适配 STM32 FreeRTOS 的系统包
                    // ==========================================
                    case "heartbeat": {
                        int uptime = data.getIntValue("uptime");
                        String status = data.getString("status");
                        log.info("💓 收到心跳 | 设备运行正常，已连续开机 {} 秒，网络状态: {}", uptime, status);
                        break;
                    }
                    case "bd_signal": {
                        int score = data.getIntValue("score");
                        String status = data.getString("status");
                        log.info("📡 北斗信号刷新 | 强度评分: {}, 状态: {}", score, status);
                        if (gatewayStatus != null) {
                            gatewayStatus.setSignalLevel(status + " (" + score + ")");
                            gatewayStatus.setLastUpdateTime(new java.text.SimpleDateFormat("HH:mm:ss").format(new Date()));
                        }
                        break;
                    }
                    case "bd_card": {
                        String ic = data.getString("ic");
                        int pindu = data.getIntValue("pindu");
                        log.info("💳 读取到北斗本机卡号: {}, 默认发送频度: {}秒", ic, pindu);
                        if (gatewayStatus != null) {
                            gatewayStatus.setLocalCardId(ic);
                        }
                        break;
                    }
                    case "bd_fki": {
                        int waitSec = data.getIntValue("wait_sec");
                        log.info("⏳ 北斗发射抑制，需等待 {} 秒", waitSec);
                        break;
                    }
                    case "log": {
                        String msg = data.getString("msg");
                        log.debug("🛠️ STM32 底层抓包/日志: {}", msg);
                        break;
                    }
                    default:
                        log.warn("收到未知命令: {}", cmd);
                        break;
                }
            } else {
                log.warn("收到一个无法识别的JSON格式: {}", jsonString);
            }
        } catch (Exception e) {
            log.error("解析STM32发来的JSON失败: {}", jsonString, e);
        }
    }


    /**
     * 【重构升级】下发 JSON 格式的围栏给 STM32
     */
    public void sendFenceToSTM32(Fence fence) {
        if (comPort == null || !comPort.isOpen()) {
            log.error("串口未打开，发送围栏失败！");
            return;
        }

        JSONObject json = new JSONObject();
        json.put("cmd", "set_fence");
        json.put("id", fence.getId());
        json.put("deviceId", fence.getDeviceId());
        json.put("type", 2); // 统一转为多边形

        JSONArray pointsArray = new JSONArray();
        if (fence.getType() == 1) { // 圆形离散化
            log.info("圆形围栏检测到，自动离散化为36边形...");
            List<JSONObject> points = generatePolygonFromCircle(fence.getCenterLat(), fence.getCenterLng(), fence.getRadius(), 36);
            pointsArray.addAll(points);
        } else { // 原本就是多边形
            try {
                JSONArray parsedPoints = JSON.parseArray(fence.getPointsJson());
                pointsArray.addAll(parsedPoints);
            } catch (Exception e) {
                log.error("解析多边形顶点JSON失败: ", e);
                return;
            }
        }
        json.put("points", pointsArray);

        String jsonCommand = json.toJSONString() + "\r\n";
        byte[] bytesToSend = jsonCommand.getBytes(StandardCharsets.UTF_8);
        comPort.writeBytes(bytesToSend, bytesToSend.length);
        log.info("已下发设置围栏指令: {}", jsonCommand.trim());
    }

    /**
     * 【重构升级】下发 JSON 格式的删除围栏指令
     */
    public void sendDeleteFenceCommand(Long fenceId) {
        if (comPort == null || !comPort.isOpen()) {
            log.error("串口未打开，发送删除围栏指令失败！");
            return;
        }

        JSONObject json = new JSONObject();
        json.put("cmd", "del_fence");
        json.put("id", fenceId);

        String jsonCommand = json.toJSONString() + "\r\n";
        byte[] bytesToSend = jsonCommand.getBytes(StandardCharsets.UTF_8);
        comPort.writeBytes(bytesToSend, bytesToSend.length);
        log.info("已下发删除围栏指令: {}", jsonCommand.trim());
    }

    /**
     * 【重构升级】下发 JSON 格式的短报文发送请求
     */
    public boolean sendMessageToMarine(String targetDeviceId, String content) {
        if (!gatewayStatus.isAllowSend()) {
            return false;
        }
        if (comPort == null || !comPort.isOpen()) {
            return false;
        }

        JSONObject json = new JSONObject();
        json.put("cmd", "send_msg");
        json.put("target", targetDeviceId);
        json.put("content", content);

        String jsonCommand = json.toJSONString() + "\r\n";
        byte[] bytesToSend = jsonCommand.getBytes(StandardCharsets.UTF_8);
        comPort.writeBytes(bytesToSend, bytesToSend.length);
        log.info("已下发短报文发送指令: {}", jsonCommand.trim());
        return true;
    }

    public void sendRebootCommand() {
        if (comPort == null || !comPort.isOpen()) {
            throw new RuntimeException("串口未连接，无法发送重启指令！");
        }

        JSONObject json = new JSONObject();
        json.put("cmd", "reboot");

        String jsonCommand = json.toJSONString() + "\r\n";
        byte[] bytesToSend = jsonCommand.getBytes(StandardCharsets.UTF_8);
        comPort.writeBytes(bytesToSend, bytesToSend.length);
        log.info("已下发远程重启指令: {}", jsonCommand.trim());
    }

    @PreDestroy
    public void close() {
        if (comPort != null && comPort.isOpen()) {
            comPort.closePort();
            log.info("成功关闭串口: {}", config.getPortName());
        }
    }
}