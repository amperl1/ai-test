package org.example.controller;

import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversation;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationParam;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationResult;
import com.alibaba.dashscope.common.MultiModalMessage;
import com.alibaba.dashscope.common.Role;
import com.alibaba.dashscope.utils.Constants;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import jakarta.annotation.Resource;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.example.model.ChatMessageRequest;
import org.example.model.EmbeddingRequest;
import org.example.model.ImageGenRequest;
import org.example.model.TtsRequest;
import org.example.model.SpeechRecognitionRequest;
import org.example.model.SpeechRecognitionResponse;
import org.example.service.DashScopeEmbeddingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 多模态模型控制器 - 包含4-8类型模型的调用接口
 * 
 * 4. 全模态/实时模型：通义千问-Omni-Turbo
 * 5. 语音模型：通义千问-TTS
 * 6. 图像生成：通义千问-Image
 * 7. 向量模型：通用文本向量-v3
 * 8. 第三方模型：DeepSeek-V3 / DeepSeek-R1
 */
@RestController
@RequestMapping("/ai/multimodal")
public class MultiModalController {

    @Resource(name = "qwenOmniTurboModel")
    private ChatModel qwenOmniTurboModel;

    @Resource(name = "qwenTtsModel")
    private ChatModel qwenTtsModel;

    @Resource(name = "qwenImageModel")
    private ChatModel qwenImageModel;

    @Resource
    private DashScopeEmbeddingService dashScopeEmbeddingService;

    @Resource(name = "deepSeekV3Model")
    private ChatModel deepSeekV3Model;

    @Resource(name = "deepSeekR1Model")
    private ChatModel deepSeekR1Model;

    @Value("${qwen.api.key}")
    private String qwenApiKey;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== 4. 全模态/实时模型接口 ====================

    /**
     * 全模态对话 - 通义千问-Omni-Turbo
     * 支持文本、图像、音频输入
     */
    @PostMapping("/omni/chat")
    public String omniChat(@org.springframework.web.bind.annotation.RequestBody ChatMessageRequest request) {
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(Collections.singletonList(UserMessage.from(request.getMessage())))
                .build();

        ChatResponse response = qwenOmniTurboModel.chat(chatRequest);
        return response.aiMessage().text();
    }

    // ==================== 5. 语音模型接口 ====================

    /**
     * 语音合成 - 通义千问-TTS
     * 返回音频文件的Base64编码
     */
    @PostMapping("/tts")
    public Map<String, String> textToSpeech(@org.springframework.web.bind.annotation.RequestBody TtsRequest request) {
        Map<String, String> result = new HashMap<>();
        
        try {
            // 构建请求体
            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("model", "qwen-tts");
            
            ObjectNode inputNode = objectMapper.createObjectNode();
            inputNode.put("text", request.getText());
            requestBody.set("input", inputNode);
            
            ObjectNode voiceNode = objectMapper.createObjectNode();
            voiceNode.put("voice", request.getVoice());
            requestBody.set("voice", voiceNode);
            
            // 发送请求到阿里云百炼
            Request httpRequest = new Request.Builder()
                    .url("https://dashscope.aliyuncs.com/compatible-mode/v1/audio/speech")
                    .header("Authorization", "Bearer " + qwenApiKey)
                    .header("Content-Type", "application/json")
                    .post(okhttp3.RequestBody.create(
                            requestBody.toString(),
                            okhttp3.MediaType.parse("application/json")
                    ))
                    .build();

            try (Response response = httpClient.newCall(httpRequest).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    // 将音频数据转为Base64
                    byte[] audioData = response.body().bytes();
                    String base64Audio = Base64.getEncoder().encodeToString(audioData);
                    
                    result.put("success", "true");
                    result.put("audioBase64", base64Audio);
                    result.put("format", request.getFormat());
                    result.put("message", "语音合成成功");
                } else {
                    result.put("success", "false");
                    result.put("message", "语音合成失败: " + response.message());
                }
            }
        } catch (IOException e) {
            result.put("success", "false");
            result.put("message", "请求异常: " + e.getMessage());
        }
        
        return result;
    }

    // ==================== 6. 图像生成接口 ====================

    /**
     * 图像生成 - 通义千问-Image
     * 使用阿里云 DashScope SDK 官方方式调用
     * 主模型失败时自动尝试备用模型
     */
    @PostMapping("/image/generate")
    public Map<String, Object> generateImage(@org.springframework.web.bind.annotation.RequestBody ImageGenRequest request) {
        Map<String, Object> result = tryGenerateImage(request, "qwen-image-2.0-pro");
        
        // 如果主模型失败，尝试备用模型
        if (!(Boolean) result.get("success")) {
            System.out.println("主模型 qwen-image-2.0-pro 失败，尝试备用模型 qwen-image-2.0...");
            result = tryGenerateImage(request, "qwen-image-2.0");
            if ((Boolean) result.get("success")) {
                result.put("message", "[备用模型] " + result.get("message"));
            }
        }
        
        return result;
    }
    
    /**
     * 尝试使用指定模型生成图像
     */
    private Map<String, Object> tryGenerateImage(ImageGenRequest request, String modelName) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 设置北京地域 URL
            Constants.baseHttpApiUrl = "https://dashscope.aliyuncs.com/api/v1";
            
            // 创建多模态对话实例
            MultiModalConversation conv = new MultiModalConversation();
            
            // 构建用户消息
            MultiModalMessage userMessage = MultiModalMessage.builder()
                    .role(Role.USER.getValue())
                    .content(Arrays.asList(
                            Collections.singletonMap("text", request.getPrompt())
                    ))
                    .build();
            
            // 构建参数
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("watermark", false);
            parameters.put("prompt_extend", true);
            parameters.put("size", request.getSize().replace("x", "*"));  // 将 1024x1024 转为 1024*1024
            parameters.put("n", request.getN());
            
            System.out.println("[" + modelName + "] 图像生成请求 - prompt: " + request.getPrompt());
            System.out.println("[" + modelName + "] 图像生成请求 - size: " + parameters.get("size"));
            System.out.println("[" + modelName + "] 图像生成请求 - n: " + request.getN());
            
            // 构建请求参数
            MultiModalConversationParam param = MultiModalConversationParam.builder()
                    .apiKey(qwenApiKey)
                    .model(modelName)
                    .messages(Collections.singletonList(userMessage))
                    .parameters(parameters)
                    .build();
            
            // 调用 API
            MultiModalConversationResult conversationResult = conv.call(param);
            
            // 解析结果
            List<String> imageUrls = new java.util.ArrayList<>();
            if (conversationResult.getOutput() != null 
                    && conversationResult.getOutput().getChoices() != null
                    && !conversationResult.getOutput().getChoices().isEmpty()) {
                
                var firstChoice = conversationResult.getOutput().getChoices().get(0);
                if (firstChoice.getMessage() != null 
                        && firstChoice.getMessage().getContent() != null) {
                    
                    for (var contentItem : firstChoice.getMessage().getContent()) {
                        if (contentItem.containsKey("image")) {
                            imageUrls.add(contentItem.get("image").toString());
                        }
                    }
                }
            }
            
            result.put("success", true);
            result.put("imageUrls", imageUrls);
            result.put("imageCount", imageUrls.size());
            result.put("message", "[" + modelName + "] 图像生成成功，共 " + imageUrls.size() + " 张图片");
            result.put("model", modelName);
            result.put("rawResult", conversationResult.toString());
            
            System.out.println("[" + modelName + "] 图像生成成功，共 " + imageUrls.size() + " 张图片");
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "[" + modelName + "] 图像生成失败: " + e.getMessage());
            result.put("model", modelName);
            System.out.println("[" + modelName + "] 图像生成失败: " + e.getMessage());
        }
        
        return result;
    }

    // ==================== 7. 向量模型接口 ====================

    /**
     * 单条文本嵌入 - 使用本地 Ollama qwen3-embedding:0.6b 模型
     */
    @PostMapping("/embedding")
    public Map<String, Object> embedding(@org.springframework.web.bind.annotation.RequestBody EmbeddingRequest request) {
        Map<String, Object> result = new HashMap<>();

        try {
            String input = request.getInput();
            if (input == null || input.isEmpty()) {
                if (request.getInputs() != null && !request.getInputs().isEmpty()) {
                    input = request.getInputs().get(0);
                }
            }

            if (input == null || input.isEmpty()) {
                result.put("success", false);
                result.put("message", "输入文本不能为空");
                return result;
            }

            List<Float> vector = dashScopeEmbeddingService.embed(input);

            result.put("success", true);
            result.put("embedding", vector);
            result.put("dimension", vector.size());
            result.put("message", "嵌入成功");
            result.put("model", "qwen3-embedding:0.6b (local)");

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "嵌入失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 批量文本嵌入 - 使用本地 Ollama qwen3-embedding:0.6b 模型
     */
    @PostMapping("/embedding/batch")
    public Map<String, Object> embeddingBatch(@org.springframework.web.bind.annotation.RequestBody EmbeddingRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            List<String> inputs = request.getInputs();
            if (inputs == null || inputs.isEmpty()) {
                result.put("success", false);
                result.put("message", "输入文本列表不能为空");
                return result;
            }
            
            List<List<Float>> embeddingsList = dashScopeEmbeddingService.embedBatch(inputs);
            
            result.put("success", true);
            result.put("embeddings", embeddingsList);
            result.put("count", embeddingsList.size());
            result.put("message", "批量嵌入成功");
            result.put("model", "qwen3-embedding:0.6b (local)");
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "批量嵌入失败: " + e.getMessage());
        }
        
        return result;
    }

    // ==================== 8. 第三方模型接口 ====================

    /**
     * DeepSeek-V3 对话
     */
    @PostMapping("/deepseek/chat")
    public String deepSeekChat(@org.springframework.web.bind.annotation.RequestBody ChatMessageRequest request) {
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(Collections.singletonList(UserMessage.from(request.getMessage())))
                .build();

        ChatResponse response = deepSeekV3Model.chat(chatRequest);
        return response.aiMessage().text();
    }

    /**
     * DeepSeek-R1 推理对话
     */
    @PostMapping("/deepseek/r1/chat")
    public String deepSeekR1Chat(@org.springframework.web.bind.annotation.RequestBody ChatMessageRequest request) {
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(Collections.singletonList(UserMessage.from(request.getMessage())))
                .build();

        ChatResponse response = deepSeekR1Model.chat(chatRequest);
        return response.aiMessage().text();
    }

    /**
     * 模型对比测试 - 同时调用多个模型
     */
    @PostMapping("/compare")
    public Map<String, String> compareModels(@org.springframework.web.bind.annotation.RequestBody ChatMessageRequest request) {
        Map<String, String> results = new HashMap<>();
        String message = request.getMessage();
        
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(Collections.singletonList(UserMessage.from(message)))
                .build();
        
        // 通义千问-Omni-Turbo
        try {
            ChatResponse response = qwenOmniTurboModel.chat(chatRequest);
            results.put("qwen-omni-turbo", response.aiMessage().text());
        } catch (Exception e) {
            results.put("qwen-omni-turbo", "调用失败: " + e.getMessage());
        }
        
        // DeepSeek-V3
        try {
            ChatResponse response = deepSeekV3Model.chat(chatRequest);
            results.put("deepseek-v3", response.aiMessage().text());
        } catch (Exception e) {
            results.put("deepseek-v3", "调用失败: " + e.getMessage());
        }
        
        // DeepSeek-R1
        try {
            ChatResponse response = deepSeekR1Model.chat(chatRequest);
            results.put("deepseek-r1", response.aiMessage().text());
        } catch (Exception e) {
            results.put("deepseek-r1", "调用失败: " + e.getMessage());
        }
        
        return results;
    }

    // ==================== 9. 语音识别接口 ====================

    /**
     * 语音识别 - 文件上传方式（非实时）
     * 支持 paraformer-v1 和 paraformer-v2
     */
    @PostMapping("/asr/recognize")
    public SpeechRecognitionResponse recognizeSpeech(
            @org.springframework.web.bind.annotation.RequestBody SpeechRecognitionRequest request) {
        
        try {
            // 使用 DashScope SDK 进行语音识别
            com.alibaba.dashscope.audio.asr.recognition.Recognition recognizer = 
                new com.alibaba.dashscope.audio.asr.recognition.Recognition();
            
            com.alibaba.dashscope.audio.asr.recognition.RecognitionParam param = 
                com.alibaba.dashscope.audio.asr.recognition.RecognitionParam.builder()
                    .model(request.getModel())
                    .format(request.getFormat())
                    .sampleRate(request.getSampleRate())
                    .apiKey(qwenApiKey)
                    .build();
            
            // 这里应该接收音频文件，简化示例返回提示
            SpeechRecognitionResponse response = new SpeechRecognitionResponse();
            response.setSuccess(true);
            response.setMessage("请使用 WebSocket 实时语音识别接口 /ws/asr");
            response.setModel(request.getModel());
            return response;
            
        } catch (Exception e) {
            return SpeechRecognitionResponse.error("语音识别初始化失败: " + e.getMessage());
        }
    }
}