package org.example.controller;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import jakarta.annotation.Resource;
import org.example.model.ChatMessageRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AiTestController {

    @Resource(name = "qwenChatModel")
    ChatModel qwenChatModel;

    @Resource(name = "qwenStreamingChatModel")
    StreamingChatModel streamingChatModel;

    /**
     * 简单对话 - 使用 JSON Body
     */
    @PostMapping("/chat")
    public String chat(@RequestBody ChatMessageRequest request) {
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(Collections.singletonList(UserMessage.from(request.getMessage())))
                .build();

        ChatResponse response = qwenChatModel.chat(chatRequest);
        return response.aiMessage().text();
    }

    /**
     * 简单对话 - 使用 Map 接收 JSON Body
     */
    @PostMapping("/chat/json")
    public String chatJson(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "你好");
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(Collections.singletonList(UserMessage.from(message)))
                .build();

        ChatResponse response = qwenChatModel.chat(chatRequest);
        return response.aiMessage().text();
    }

    /**
     * 流式对话接口 - 使用 SSE 格式返回
     * 注意：使用 deferContextual 确保 SecurityContext 在异步线程中可用
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@RequestBody ChatMessageRequest request) {
        return Flux.deferContextual(contextView -> {
            Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();

            ChatRequest chatRequest = ChatRequest.builder()
                    .messages(Collections.singletonList(UserMessage.from(request.getMessage())))
                    .build();

            streamingChatModel.chat(chatRequest, new StreamingChatResponseHandler() {
                @Override
                public void onPartialResponse(String partialResponse) {
                    // LangChain4j 返回的就是增量内容，直接发送
                    sink.tryEmitNext(partialResponse);
                }

                @Override
                public void onCompleteResponse(ChatResponse completeResponse) {
                    sink.tryEmitComplete();
                }

                @Override
                public void onError(Throwable error) {
                    sink.tryEmitError(error);
                }
            });

            return sink.asFlux();
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    /**
     * 测试接口
     */
    @PostMapping("/test")
    public String test() {
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(Collections.singletonList(UserMessage.from("你好，请介绍一下自己")))
                .build();

        ChatResponse response = qwenChatModel.chat(chatRequest);
        return response.aiMessage().text();
    }

//    /**
//     * 流式测试接口
//     */
//    @PostMapping(value = "/test/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
//    public Flux<String> testStream() {
//        return chatStream("你好，请介绍一下自己");
//    }
}
