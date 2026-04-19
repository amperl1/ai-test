package org.example.facotry;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
public class AiFactory {

    @Value("${qwen.api.key}")
    private String qwenApiKey;

    @Bean("qwenChatModel")
    public ChatModel getInstance() {
        return OpenAiChatModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("qwen3.5-397b-a17b")
                .build();
    }

    @Bean("qwenPlusChatModel")
    public ChatModel qwenChatModel() {
        return OpenAiChatModel.builder()
                .apiKey(qwenApiKey)
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .modelName("qwen3.6-plus")
                .build();
    }

    @Bean("qwenStreamingChatModel")
    public StreamingChatModel qwenStreamingChatModel() {
        return OpenAiStreamingChatModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("qwen3.6-flash")
                .build();
    }

    // ==================== 4. 全模态/实时模型 ====================
    /**
     * 通义千问-Omni-Turbo：全模态模型，支持文本、图像、音频输入
     */
    @Bean("qwenOmniTurboModel")
    public ChatModel qwenOmniTurboModel() {
        return OpenAiChatModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("qwen3.5-omni-plus-2026-03-15")
                .build();
    }

    // ==================== 5. 语音模型 ====================
    /**
     * 通义千问-TTS：语音合成模型
     * 注意：TTS模型需要通过HTTP API调用，这里仅作配置参考
     */
    @Bean("qwenTtsModel")
    public ChatModel qwenTtsModel() {
        return OpenAiChatModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("qwen3-tts-vd-2026-01-26")
                .build();
    }

    // ==================== 6. 图像生成模型 ====================
    /**
     * 通义千问-Image：图像生成模型
     * 注意：图像生成模型需要通过HTTP API调用，这里仅作配置参考
     */
    @Bean("qwenImageModel")
    public ChatModel qwenImageModel() {
        return OpenAiChatModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("qwen-image-2.0")
                .build();
    }

    // ==================== 7. 向量模型 ====================
    /**
     * 通用文本向量-v3：文本嵌入模型
     */
    @Bean("textEmbeddingV3Model")
    public EmbeddingModel textEmbeddingV3Model() {
        return OpenAiEmbeddingModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("qwen3-vl-embedding")
                .build();
    }

    // ==================== 8. 第三方模型 ====================
    /**
     * DeepSeek-V3：第三方大模型（通过阿里云百炼调用）
     */
    @Bean("deepSeekV3Model")
    public ChatModel deepSeekV3Model() {
        return OpenAiChatModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("qwen3.6-flash-2026-04-16")
                .build();
    }

    /**
     * DeepSeek-R1：第三方推理模型（通过阿里云百炼调用）
     */
    @Bean("deepSeekR1Model")
    public ChatModel deepSeekR1Model() {
        return OpenAiChatModel.builder()
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .apiKey(qwenApiKey)
                .modelName("tongyi-xiaomi-analysis-flash")
                .build();
    }
}
