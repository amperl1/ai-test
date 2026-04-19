package org.example.service;

import com.alibaba.dashscope.embeddings.TextEmbedding;
import com.alibaba.dashscope.embeddings.TextEmbeddingParam;
import com.alibaba.dashscope.embeddings.TextEmbeddingResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DashScope 原生嵌入服务
 * 用于调用不支持 OpenAI 兼容模式的模型（如 qwen3-vl-embedding）
 */
@Service
public class DashScopeEmbeddingService {

    @Value("${qwen.api.key}")
    private String apiKey;

    private static final String MODEL_NAME = "tongyi-embedding-vision-plus-2026-03-06";

    /**
     * 单文本嵌入
     */
    public List<Float> embed(String text) throws Exception {
        TextEmbedding embedding = new TextEmbedding();
        
        TextEmbeddingParam param = TextEmbeddingParam.builder()
                .model(MODEL_NAME)
                .apiKey(apiKey)
                .text(text)
                .build();
        
        TextEmbeddingResult result = embedding.call(param);
        
        // 提取向量
        if (result.getOutput() != null && !result.getOutput().getEmbeddings().isEmpty()) {
            List<Double> embeddingList = result.getOutput().getEmbeddings().get(0).getEmbedding();
            // 转换为 Float
            return embeddingList.stream()
                    .map(Double::floatValue)
                    .collect(Collectors.toList());
        }
        
        throw new RuntimeException("嵌入结果为空");
    }

    /**
     * 批量文本嵌入
     */
    public List<List<Float>> embedBatch(List<String> texts) throws Exception {
        List<List<Float>> results = new ArrayList<>();
        
        // DashScope 批量嵌入需要逐个调用（SDK 不支持 List<String>）
        for (String text : texts) {
            results.add(embed(text));
        }
        
        return results;
    }
}
