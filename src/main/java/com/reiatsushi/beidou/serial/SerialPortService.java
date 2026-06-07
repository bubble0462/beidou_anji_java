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
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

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

    // Task 4 新增：串口状态管理
    private final AtomicBoolean isConnected = new AtomicBoolean(false);
    private final ExecutorService reconnectExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "serial-reconnect");
        t.setDaemon(true);
        return t;
    });

    @PostConstruct
    public void init() {
        gatewayStatus.setSerialEnabled(config.isEnable());
        gatewayStatus.setSerialPortName(config.getPortName());

        if (!config.isEnable()) {
            log.warn("串口功能已禁用（project.serial.enable=false）");
            gatewayStatus.setSerialStatus("DISABLED");
            return;
        }

        openPort();
    }

    /**
     * 打开串口（支持重连调用）
     */
    public synchronized boolean openPort() {
        if (isConnected.get() && comPort != null && comPort.isOpen()) {
            log.debug("串口已经是打开状态");
            return true;
        }

        try {
            comPort = SerialPort.getCommPort(config.getPortName());
            comPort.setBaudRate(config.getBaudRate());
            comPort.setParity(SerialPort.NO_PARITY);
            comPort.setNumDataBits(config.getDataBits());
            comPort.setNumStopBits(config.getStopBits() == 1 ? SerialPort.ONE_STOP_BIT : SerialPort.TWO_STOP_BITS);

            if (comPort.openPort()) {
                log.info("✅ 串口打开成功: {}, 波特率: {}", config.getPortName(), config.getBaudRate());
                isConnected.set(true);
                gatewayStatus.setSerialStatus("CONNECTED");
                gatewayStatus.setSerialErrorMsg("");
                gatewayStatus.setReconnectAttempts(0);
                startListening();
                return true;
            } else {
                String err = "串口打开失败，可能被其他程序占用或端口不存在";
                log.error("❌ {}: {}", err, config.getPortName());
                gatewayStatus.setSerialStatus("ERROR");
                gatewayStatus.setSerialErrorMsg(err);
                return false;
            }
        } catch (Exception e) {
            String err = "串口初始化异常: " + e.getMessage();
            log.error("❌ {}", err, e);
            gatewayStatus.setSerialStatus("ERROR");
            gatewayStatus.setSerialErrorMsg(err);
            return false;
        }
    }

    /**
     * 定时重连任务（每 30 秒检查一次）
     */
    @Scheduled(fixedDelay = 30000)
    public void scheduledReconnect() {
        if (!config.isEnable()) return;
        if (isConnected.get() && comPort != null && comPort.isOpen()) return;

        int attempts = gatewayStatus.getReconnectAttempts();
        if (attempts >= GatewayStatus.MAX_RECONNECT_ATTEMPTS) {
            if (attempts == GatewayStatus.MAX_RECONNECT_ATTEMPTS) {
                log.error("串口重连已达最大次数({})，停止自动重连，请检查硬件连接",
                        GatewayStatus.MAX_RECONNECT_ATTEMPTS);
                gatewayStatus.setSerialStatus("ERROR");
                gatewayStatus.setSerialErrorMsg("重连次数超限，请检查串口设备和连接");
            }
            return;
        }

        gatewayStatus.setReconnectAttempts(attempts + 1);
        log.info("尝试第 {} 次重连串口...", gatewayStatus.getReconnectAttempts());

        reconnectExecutor.submit(() -> {
            if (openPort()) {
                log.info("串口重连成功");
            }
        });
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

                try {
                    int bytesAvailable = comPort.bytesAvailable();
                    if (bytesAvailable <= 0) return;

                    byte[] newData = new byte[bytesAvailable];
                    int read = comPort.readBytes(newData, newData.length);
                    if (read <= 0) return;

                    String chunk = new String(newData, 0, read, StandardCharsets.UTF_8);
                    serialBuffer.append(chunk);

                    // 处理缓冲区分帧
                    processBuffer();
                } catch (Exception e) {
                    log.error("串口数据读取异常: ", e);
                }
            }
        });
    }

    /**
     * 处理串口缓冲区，按换行符分帧，处理 JSON 半包/坏包
     */
    private void processBuffer() {
        int newlineIndex;
        while ((newlineIndex = serialBuffer.indexOf("\n")) != -1) {
            String completeFrame = serialBuffer.substring(0, newlineIndex).trim();
            serialBuffer.delete(0, newlineIndex + 1);

            if (completeFrame.isEmpty()) continue;

            // 防缓冲区溢出
            if (serialBuffer.length() > 65536) {
                log.warn("串口缓冲区超过 64KB，执行清理");
                serialBuffer.setLength(0);
            }

            if (completeFrame.startsWith("{")) {
                // 检查 JSON 完整性（简单校验：是否有匹配的 }）
                if (!isJsonComplete(completeFrame)) {
                    log.warn("收到不完整 JSON 帧，尝试等待后续数据: {}",
                            completeFrame.substring(0, Math.min(50, completeFrame.length())));
                    // 将数据放回缓冲区（加回换行符以便再次分割）
                    serialBuffer.insert(0, completeFrame + "\n");
                    break;
                }
                log.debug("【串口完整帧】: {}", completeFrame);
                handleReceivedJson(completeFrame);
            } else {
                log.debug("【串口丢弃的非JSON数据】: {}", completeFrame);
            }
        }
    }

    /**
     * 简单 JSON 完整性检查
     */
    private boolean isJsonComplete(String json) {
        int openBraces = 0;
        boolean inString = false;
        boolean escaped = false;

        for (char c : json.toCharArray()) {
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\') {
                escaped = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
                continue;
            }
            if (!inString) {
                if (c == '{') openBraces++;
                if (c == '}') openBraces--;
            }
        }
        return openBraces == 0 && !inString;
    }

    private double convertNmeaToDecimal(double nmea) {
        if (nmea == 0) return 0.0;
        int degrees = (int) (nmea / 100);
        double minutes = nmea - (degrees * 100.0);
        return degrees + (minutes / 60.0);
    }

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
                        double rawLat = data.getDouble("lat");
                        double rawLng = data.getDouble("lng");
                        double lat = convertNmeaToDecimal(rawLat);
                        double lng = convertNmeaToDecimal(rawLng);

                        LocationLog locLog = new LocationLog();
                        locLog.setDeviceId(deviceId);
                        locLog.setLat(lat);
                        locLog.setLng(lng);
                        locLog.setCreateTime(new Date());

                        locationMapper.insert(locLog);
                        log.info("📍 位置入库成功 | 设备: {}, 坐标: {}, {}", deviceId, lat, lng);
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
                            log.info("✅ STM32 回执：围栏 (ID:{}) 生效", ackFenceId);
                            fenceMapper.updateSyncStatus(Long.valueOf(ackFenceId), 1);
                        } else {
                            String mymsg = data.getString("msg");
                            fenceMapper.updateSyncStatus(Long.valueOf(ackFenceId), 2);
                            log.error("❌ STM32 围栏 (ID:{}) 失败: {}", ackFenceId, mymsg);
                        }
                        break;
                    }
                    case "send_ack": {
                        String status = data.getString("status");
                        String target = data.getString("target");
                        if ("submitted".equals(status)) {
                            log.info("✅ 报文已提交给 STM32，目标: {}", target);
                        } else {
                            log.error("❌ STM32 报文提交失败: {}", data.getString("msg"));
                        }
                        break;
                    }
                    case "get_fences": {
                        log.info("🔄 收到STM32围栏同步请求，开始下发...");
                        List<Fence> allFences = fenceMapper.selectAll();
                        for (Fence fence : allFences) {
                            sendFenceToSTM32(fence);
                            try { Thread.sleep(500); } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                            }
                        }
                        log.info("✅ 围栏下发完毕，共 {} 条", allFences.size());
                        break;
                    }
                    case "heartbeat": {
                        int uptime = data.getIntValue("uptime");
                        String status = data.getString("status");
                        log.info("💓 心跳 | 设备运行 {} 秒，状态: {}", uptime, status);
                        break;
                    }
                    case "bd_signal": {
                        int score = data.getIntValue("score");
                        String status = data.getString("status");
                        log.info("📡 北斗信号 | 评分: {}, 状态: {}", score, status);
                        if (gatewayStatus != null) {
                            gatewayStatus.setSignalLevel(status + " (" + score + ")");
                            gatewayStatus.setLastUpdateTime(new SimpleDateFormat("HH:mm:ss").format(new Date()));
                        }
                        break;
                    }
                    case "bd_card": {
                        String ic = data.getString("ic");
                        int pindu = data.getIntValue("pindu");
                        log.info("💳 北斗卡号: {}, 频度: {}秒", ic, pindu);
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
                        log.debug("🛠️ STM32 日志: {}", msg);
                        break;
                    }
                    default:
                        log.warn("收到未知命令: {}", cmd);
                        break;
                }
            } else {
                log.warn("收到无法识别的JSON: {}", jsonString);
            }
        } catch (Exception e) {
            log.error("解析JSON失败: {}", jsonString, e);
        }
    }

    public void sendFenceToSTM32(Fence fence) {
        if (!checkPortOpen()) return;

        JSONObject json = new JSONObject();
        json.put("cmd", "set_fence");
        json.put("id", fence.getId());
        json.put("deviceId", fence.getDeviceId());
        json.put("type", 2);

        JSONArray pointsArray = new JSONArray();
        if (fence.getType() == 1) {
            log.info("圆形围栏离散化为36边形...");
            List<JSONObject> points = generatePolygonFromCircle(
                    fence.getCenterLat(), fence.getCenterLng(), fence.getRadius(), 36);
            pointsArray.addAll(points);
        } else {
            try {
                JSONArray parsedPoints = JSON.parseArray(fence.getPointsJson());
                pointsArray.addAll(parsedPoints);
            } catch (Exception e) {
                log.error("解析多边形顶点JSON失败: ", e);
                return;
            }
        }
        json.put("points", pointsArray);

        sendJson(json);
    }

    public void sendDeleteFenceCommand(Long fenceId) {
        if (!checkPortOpen()) return;

        JSONObject json = new JSONObject();
        json.put("cmd", "del_fence");
        json.put("id", fenceId);

        sendJson(json);
    }

    public boolean sendMessageToMarine(String targetDeviceId, String content) {
        if (!gatewayStatus.isAllowSend()) {
            log.warn("发送权限已关闭，拒绝发送短报文");
            return false;
        }
        if (!checkPortOpen()) return false;

        JSONObject json = new JSONObject();
        json.put("cmd", "send_msg");
        json.put("target", targetDeviceId);
        json.put("content", content);

        return sendJson(json);
    }

    public void sendRebootCommand() {
        if (!checkPortOpen()) {
            throw new RuntimeException("串口未连接，无法发送重启指令");
        }

        JSONObject json = new JSONObject();
        json.put("cmd", "reboot");

        sendJson(json);
    }

    /**
     * 统一 JSON 发送方法
     */
    private boolean sendJson(JSONObject json) {
        if (comPort == null || !comPort.isOpen()) {
            log.error("串口未打开，发送失败");
            return false;
        }

        try {
            String jsonCommand = json.toJSONString() + "\r\n";
            byte[] bytesToSend = jsonCommand.getBytes(StandardCharsets.UTF_8);
            int written = comPort.writeBytes(bytesToSend, bytesToSend.length);
            if (written > 0) {
                log.info("📤 发送: {}", jsonCommand.trim());
                return true;
            } else {
                log.error("串口写入返回 0 字节");
                return false;
            }
        } catch (Exception e) {
            log.error("串口发送异常: ", e);
            return false;
        }
    }

    /**
     * 检查串口是否打开，未打开则尝试打开
     */
    private boolean checkPortOpen() {
        if (comPort != null && comPort.isOpen()) return true;

        log.warn("串口未打开，尝试重新打开...");
        return openPort();
    }

    /**
     * 获取串口连接状态
     */
    public boolean isPortOpen() {
        return comPort != null && comPort.isOpen();
    }

    @PreDestroy
    public void close() {
        isConnected.set(false);
        if (comPort != null && comPort.isOpen()) {
            comPort.closePort();
            log.info("串口已关闭: {}", config.getPortName());
        }
        reconnectExecutor.shutdown();
    }
}
