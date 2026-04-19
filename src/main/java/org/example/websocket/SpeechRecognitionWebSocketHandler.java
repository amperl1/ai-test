package org.example.websocket;

import com.alibaba.dashscope.audio.asr.recognition.Recognition;
import com.alibaba.dashscope.audio.asr.recognition.RecognitionParam;
import com.alibaba.dashscope.audio.asr.recognition.RecognitionResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.reactivex.Flowable;
import io.reactivex.BackpressureStrategy;
import org.example.model.SpeechRecognitionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 语音识别 WebSocket 处理器
 * 支持实时音频流识别
 */
@Component
public class SpeechRecognitionWebSocketHandler extends AbstractWebSocketHandler {

    private final Environment environment;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${qwen.api.key}")
    private String qwenApiKey;
    
    public SpeechRecognitionWebSocketHandler(Environment environment) {
        this.environment = environment;
    }
    
    private String getApiKey() {
        String apiKey = environment.getProperty("qwen.api.key");
        apiKey = qwenApiKey;
        return apiKey;
    }
    
    // 存储每个会话的识别器状态
    private final Map<String, RecognitionSession> sessions = new ConcurrentHashMap<>();

    /**
     * 连接建立时
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        System.out.println("WebSocket 连接建立: " + session.getId());
        
        // 发送欢迎消息
        sendMessage(session, createJsonMessage("connected", "语音识别服务已连接，请发送配置信息", null));
    }

    /**
     * 接收文本消息（配置信息）
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        System.out.println("收到配置: " + payload);
        
        try {
            JsonNode config = objectMapper.readTree(payload);
            String type = config.has("type") ? config.get("type").asText() : "";
            
            if ("config".equals(type)) {
                // 初始化识别会话
                String model = config.has("model") ? config.get("model").asText() : "paraformer-v2";
                String format = config.has("format") ? config.get("format").asText() : "pcm";
                int sampleRate = config.has("sampleRate") ? config.get("sampleRate").asInt() : 16000;
                
                initRecognitionSession(session, model, format, sampleRate);
                sendMessage(session, createJsonMessage("ready", "语音识别已就绪，请发送音频数据", model));
            } else if ("stop".equals(type)) {
                // 停止识别
                stopRecognition(session);
                sendMessage(session, createJsonMessage("stopped", "语音识别已停止", null));
            }
        } catch (Exception e) {
            sendMessage(session, createJsonMessage("error", "配置解析失败: " + e.getMessage(), null));
        }
    }

    /**
     * 接收二进制消息（音频数据）
     */
    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) throws Exception {
        ByteBuffer payload = message.getPayload();
        RecognitionSession recognitionSession = sessions.get(session.getId());
        
        if (recognitionSession != null && recognitionSession.isActive()) {
            // 将音频数据发送到识别器
            recognitionSession.sendAudioData(payload);
        }
    }

    /**
     * 连接关闭时
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        System.out.println("WebSocket 连接关闭: " + session.getId() + ", 状态: " + status);
        
        // 清理会话
        RecognitionSession recognitionSession = sessions.remove(session.getId());
        if (recognitionSession != null) {
            recognitionSession.stop();
        }
    }

    /**
     * 初始化语音识别会话
     */
    private void initRecognitionSession(WebSocketSession session, String model, String format, int sampleRate) {
        try {
            // 停止之前的会话
            RecognitionSession oldSession = sessions.remove(session.getId());
            if (oldSession != null) {
                oldSession.stop();
            }
            
            // 创建新的识别会话
            RecognitionSession recognitionSession = new RecognitionSession(
                session, getApiKey(), model, format, sampleRate
            );
            sessions.put(session.getId(), recognitionSession);
            recognitionSession.start();
            
        } catch (Exception e) {
            System.err.println("初始化语音识别失败: " + e.getMessage());
            sendMessage(session, createJsonMessage("error", "初始化失败: " + e.getMessage(), null));
        }
    }

    /**
     * 停止识别
     */
    private void stopRecognition(WebSocketSession session) {
        RecognitionSession recognitionSession = sessions.get(session.getId());
        if (recognitionSession != null) {
            recognitionSession.stop();
        }
    }

    /**
     * 发送消息到客户端
     */
    private void sendMessage(WebSocketSession session, String message) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(message));
            }
        } catch (IOException e) {
            System.err.println("发送消息失败: " + e.getMessage());
        }
    }

    /**
     * 创建 JSON 消息
     */
    private String createJsonMessage(String type, String message, String model) {
        try {
            SpeechRecognitionResponse response = new SpeechRecognitionResponse();
            response.setSuccess(!"error".equals(type));
            response.setMessage(message);
            response.setModel(model);
            
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("type", type);
            result.put("success", response.isSuccess());
            result.put("message", response.getMessage());
            result.put("model", response.getModel());
            
            return objectMapper.writeValueAsString(result);
        } catch (Exception e) {
            return "{\"type\":\"error\",\"message\":\"消息创建失败\"}";
        }
    }

    /**
     * 语音识别会话内部类
     */
    private static class RecognitionSession {
        private final WebSocketSession webSocketSession;
        private final String apiKey;
        private final String model;
        private final String format;
        private final int sampleRate;
        private final AtomicBoolean active = new AtomicBoolean(false);
        
        private Recognition recognizer;
        private Flowable<ByteBuffer> audioFlowable;
        private io.reactivex.Emitter<ByteBuffer> audioEmitter;

        public RecognitionSession(WebSocketSession session, String apiKey, String model, 
                                  String format, int sampleRate) {
            this.webSocketSession = session;
            this.apiKey = apiKey;
            this.model = model;
            this.format = format;
            this.sampleRate = sampleRate;
        }

        public void start() {
            if (active.compareAndSet(false, true)) {
                new Thread(this::runRecognition).start();
            }
        }

        public void stop() {
            active.set(false);
            if (audioEmitter != null) {
                audioEmitter.onComplete();
            }
        }

        public boolean isActive() {
            return active.get();
        }

        public void sendAudioData(ByteBuffer data) {
            if (audioEmitter != null && active.get()) {
                audioEmitter.onNext(data);
            }
        }

        private void runRecognition() {
            try {
                // 创建音频流
                audioFlowable = Flowable.create(emitter -> {
                    this.audioEmitter = emitter;
                    // 等待直到会话停止
                    while (active.get()) {
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            break;
                        }
                    }
                }, BackpressureStrategy.BUFFER);

                // 创建识别器
                recognizer = new Recognition();
                
                // 构建参数
                RecognitionParam param = RecognitionParam.builder()
                    .model(model)
                    .format(format)
                    .sampleRate(sampleRate)
                    .apiKey(apiKey)
                    .build();

                // 流式调用
                recognizer.streamCall(param, audioFlowable)
                    .subscribe(
                        result -> {
                            // 发送识别结果
                            sendRecognitionResult(result);
                        },
                        error -> {
                            sendError("识别错误: " + error.getMessage());
                        },
                        () -> {
                            sendComplete();
                        }
                    );

            } catch (Exception e) {
                sendError("识别初始化失败: " + e.getMessage());
            }
        }

        private void sendRecognitionResult(RecognitionResult result) {
            try {
                if (result.getSentence() != null) {
                    Map<String, Object> msg = new java.util.HashMap<>();
                    msg.put("type", result.isSentenceEnd() ? "final" : "interim");
                    msg.put("text", result.getSentence().getText());
                    msg.put("beginTime", result.getSentence().getBeginTime());
                    msg.put("endTime", result.getSentence().getEndTime());
                    msg.put("isFinal", result.isSentenceEnd());
                    
                    String json = new ObjectMapper().writeValueAsString(msg);
                    webSocketSession.sendMessage(new TextMessage(json));
                }
            } catch (Exception e) {
                System.err.println("发送结果失败: " + e.getMessage());
            }
        }

        private void sendError(String error) {
            try {
                Map<String, Object> msg = new java.util.HashMap<>();
                msg.put("type", "error");
                msg.put("message", error);
                
                String json = new ObjectMapper().writeValueAsString(msg);
                webSocketSession.sendMessage(new TextMessage(json));
            } catch (Exception e) {
                System.err.println("发送错误失败: " + e.getMessage());
            }
        }

        private void sendComplete() {
            try {
                Map<String, Object> msg = new java.util.HashMap<>();
                msg.put("type", "complete");
                msg.put("message", "识别完成");
                
                String json = new ObjectMapper().writeValueAsString(msg);
                webSocketSession.sendMessage(new TextMessage(json));
            } catch (Exception e) {
                System.err.println("发送完成消息失败: " + e.getMessage());
            }
        }
    }
}
