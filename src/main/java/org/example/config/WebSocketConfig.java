package org.example.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.example.websocket.SpeechRecognitionWebSocketHandler;

/**
 * WebSocket 配置
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final SpeechRecognitionWebSocketHandler speechRecognitionHandler;

    public WebSocketConfig(SpeechRecognitionWebSocketHandler speechRecognitionHandler) {
        this.speechRecognitionHandler = speechRecognitionHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 注册语音识别 WebSocket 处理器
        registry.addHandler(speechRecognitionHandler, "/ws/asr")
                .setAllowedOrigins("*");
    }
}
