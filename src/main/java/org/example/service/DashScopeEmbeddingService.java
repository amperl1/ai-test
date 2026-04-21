package org.example.service;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 本地 Ollama 嵌入服务
 * 使用本地的 qwen3-embedding:0.6b 模型进行文本嵌入
 */
@Service
public class DashScopeEmbeddingService {

    private final EmbeddingModel embeddingModel;

    public DashScopeEmbeddingService() {
        // 初始化本地 Ollama 嵌入模型
        this.embeddingModel = OllamaEmbeddingModel.builder()
                .baseUrl("http://localhost:11434")
                .modelName("qwen3-embedding:0.6b")
                .build();
    }

    /**
     * 单文本嵌入
     */
    public List<Float> embed(String text) throws Exception {
        return embeddingModel.embed(TextSegment.from(text)).content().vectorAsList();
    }

    /**
     * 批量文本嵌入
     */
    public List<List<Float>> embedBatch(List<String> texts) throws Exception {
        List<TextSegment> textSegments = texts.stream()
                .map(TextSegment::from)
                .toList();
        
        return embeddingModel.embedAll(textSegments).content().stream()
                .map(embedding -> embedding.vectorAsList())
                .toList();
    }
}