package org.example.service;

import jakarta.annotation.Resource;
import org.example.model.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 知识库服务
 */
@Service
public class KnowledgeBaseService {

    @Resource
    private MinioService minioService;

    @Resource
    private DashScopeEmbeddingService embeddingService;

    // 内存存储（实际生产环境应使用数据库）
    private final Map<String, KnowledgeBase> knowledgeBases = new ConcurrentHashMap<>();
    private final Map<String, KnowledgeDocument> documents = new ConcurrentHashMap<>();
    private final Map<String, List<KnowledgeDocument.TextSegment>> segmentStore = new ConcurrentHashMap<>();

    /**
     * 创建知识库
     */
    public KnowledgeBase createKnowledgeBase(String name, String description, String owner) {
        String id = UUID.randomUUID().toString();
        KnowledgeBase kb = new KnowledgeBase(id, name, description, owner);
        knowledgeBases.put(id, kb);
        return kb;
    }

    /**
     * 获取知识库列表
     */
    public List<KnowledgeBase> listKnowledgeBases(String owner) {
        return knowledgeBases.values().stream()
                .filter(kb -> kb.getOwner().equals(owner))
                .sorted(Comparator.comparing(KnowledgeBase::getCreateTime).reversed())
                .collect(Collectors.toList());
    }

    /**
     * 获取知识库详情
     */
    public KnowledgeBase getKnowledgeBase(String id) {
        KnowledgeBase kb = knowledgeBases.get(id);
        if (kb != null) {
            // 加载文档列表
            List<KnowledgeDocument> docs = documents.values().stream()
                    .filter(doc -> doc.getKnowledgeBaseId().equals(id))
                    .sorted(Comparator.comparing(KnowledgeDocument::getUploadTime).reversed())
                    .collect(Collectors.toList());
            kb.setDocuments(docs);
            kb.setDocumentCount(docs.size());
        }
        return kb;
    }

    /**
     * 删除知识库
     */
    public void deleteKnowledgeBase(String id) {
        KnowledgeBase kb = knowledgeBases.remove(id);
        if (kb != null) {
            // 删除关联的文档
            documents.values().removeIf(doc -> doc.getKnowledgeBaseId().equals(id));
            segmentStore.remove(id);
        }
    }

    /**
     * 上传文档到知识库
     */
    public KnowledgeDocument uploadDocument(String knowledgeBaseId, MultipartFile file, String owner) {
        KnowledgeBase kb = knowledgeBases.get(knowledgeBaseId);
        if (kb == null || !kb.getOwner().equals(owner)) {
            throw new RuntimeException("知识库不存在或无权限");
        }

        String docId = UUID.randomUUID().toString();
        String fileName = file.getOriginalFilename();
        String fileType = getFileExtension(fileName);

        try {
            // 上传到 MinIO
            String fileUrl = minioService.uploadFile(file, "knowledge-base/" + knowledgeBaseId);

            // 创建文档记录
            KnowledgeDocument document = new KnowledgeDocument(docId, knowledgeBaseId, fileName, fileType, file.getSize());
            document.setFileUrl(fileUrl);
            document.setStatus("PROCESSING");
            documents.put(docId, document);

            // 异步处理文档
            processDocumentAsync(document);

            // 更新知识库文档数
            kb.setDocumentCount(kb.getDocumentCount() + 1);
            kb.setUpdateTime(LocalDateTime.now());

            return document;
        } catch (Exception e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 处理文档
     */
    private void processDocumentAsync(KnowledgeDocument document) {
        new Thread(() -> {
            try {
                // 读取文件内容
                String content = extractTextContent(document);
                document.setContent(content);

                // 分割文本
                List<KnowledgeDocument.TextSegment> segments = splitText(content, document);

                // 生成向量
                for (KnowledgeDocument.TextSegment segment : segments) {
                    List<Float> embedding = embeddingService.embed(segment.getText());
                    segment.setEmbedding(embedding);
                }

                document.setSegments(segments);
                document.setStatus("PROCESSED");
                document.setProcessTime(LocalDateTime.now());

                // 存储到向量库
                storeSegments(document.getKnowledgeBaseId(), segments);

            } catch (Exception e) {
                document.setStatus("FAILED");
                document.setErrorMessage(e.getMessage());
            }
        }).start();
    }

    /**
     * 提取文本内容
     */
    private String extractTextContent(KnowledgeDocument document) throws Exception {
        // 从 MinIO 下载文件
        byte[] fileData;
        try (InputStream inputStream = minioService.downloadFile(document.getFileUrl())) {
            fileData = inputStream.readAllBytes();
        }

        String fileType = document.getFileType().toLowerCase();

        switch (fileType) {
            case "txt":
            case "md":
            case "json":
            case "xml":
            case "csv":
                return new String(fileData, StandardCharsets.UTF_8);

            case "doc":
            case "docx":
                // 简化处理，实际应使用 Apache POI
                return "[Word文档内容提取需要额外依赖]";

            case "pdf":
                // 简化处理，实际应使用 PDFBox
                return "[PDF内容提取需要额外依赖]";

            default:
                return new String(fileData, StandardCharsets.UTF_8);
        }
    }

    /**
     * 分割文本
     */
    private List<KnowledgeDocument.TextSegment> splitText(String content, KnowledgeDocument document) {
        List<KnowledgeDocument.TextSegment> segments = new ArrayList<>();

        // 简单分割：按段落和长度
        int maxLength = 500;
        int overlap = 50;

        int index = 0;
        int segmentIndex = 0;

        while (index < content.length()) {
            int end = Math.min(index + maxLength, content.length());

            // 尝试在句子边界分割
            if (end < content.length()) {
                int lastPeriod = content.lastIndexOf("。", end);
                int lastNewline = content.lastIndexOf("\n", end);
                int lastSpace = content.lastIndexOf(" ", end);

                int splitPos = Math.max(lastPeriod, Math.max(lastNewline, lastSpace));
                if (splitPos > index) {
                    end = splitPos + 1;
                }
            }

            String text = content.substring(index, end).trim();
            if (!text.isEmpty()) {
                String segmentId = document.getId() + "_seg_" + segmentIndex;
                KnowledgeDocument.TextSegment segment = new KnowledgeDocument.TextSegment(segmentId, text, segmentIndex);
                segments.add(segment);
                segmentIndex++;
            }

            // 关键修复：确保索引向前移动，避免无限循环
            int nextIndex = end - overlap;
            if (nextIndex <= index) {
                // 如果重叠导致索引没有前进，强制前进至少1个字符
                nextIndex = end;
            }
            index = nextIndex;
        }

        return segments;
    }

    /**
     * 存储文本片段
     */
    private void storeSegments(String knowledgeBaseId, List<KnowledgeDocument.TextSegment> segments) {
        segmentStore.computeIfAbsent(knowledgeBaseId, k -> new ArrayList<>()).addAll(segments);
    }

    /**
     * 搜索知识库
     */
    public List<SearchResult> search(SearchRequest request) throws Exception {
        String knowledgeBaseId = request.getKnowledgeBaseId();
        String query = request.getQuery();
        int topK = request.getTopK();
        double threshold = request.getThreshold();

        // 获取查询向量
        List<Float> queryVector = embeddingService.embed(query);

        // 获取所有片段
        List<KnowledgeDocument.TextSegment> allSegments = segmentStore.getOrDefault(knowledgeBaseId, new ArrayList<>());

        // 计算相似度并排序
        List<SearchResult> results = new ArrayList<>();

        for (KnowledgeDocument.TextSegment segment : allSegments) {
            if (segment.getEmbedding() == null) continue;

            double similarity = cosineSimilarity(queryVector, segment.getEmbedding());

            if (similarity >= threshold) {
                // 查找文档信息
                String docId = segment.getId().split("_seg_")[0];
                KnowledgeDocument doc = documents.get(docId);

                SearchResult result = new SearchResult(
                    segment.getId(),
                    segment.getText(),
                    docId,
                    doc != null ? doc.getFileName() : "未知文档",
                    similarity,
                    segment.getIndex()
                );
                results.add(result);
            }
        }

        // 按相似度排序并取前 K 个
        return results.stream()
                .sorted(Comparator.comparing(SearchResult::getScore).reversed())
                .limit(topK)
                .collect(Collectors.toList());
    }

    /**
     * 计算余弦相似度
     */
    private double cosineSimilarity(List<Float> vec1, List<Float> vec2) {
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < vec1.size(); i++) {
            dotProduct += vec1.get(i) * vec2.get(i);
            norm1 += vec1.get(i) * vec1.get(i);
            norm2 += vec2.get(i) * vec2.get(i);
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * 删除文档
     */
    public void deleteDocument(String docId, String owner) {
        KnowledgeDocument doc = documents.get(docId);
        if (doc == null) {
            throw new RuntimeException("文档不存在");
        }

        KnowledgeBase kb = knowledgeBases.get(doc.getKnowledgeBaseId());
        if (kb == null || !kb.getOwner().equals(owner)) {
            throw new RuntimeException("无权限删除");
        }

        // 删除文件
        try {
            minioService.deleteFile(doc.getFileUrl());
        } catch (Exception e) {
            System.err.println("删除文件失败: " + e.getMessage());
        }

        // 删除文档记录
        documents.remove(docId);

        // 删除关联的片段
        List<KnowledgeDocument.TextSegment> segments = segmentStore.get(doc.getKnowledgeBaseId());
        if (segments != null) {
            segments.removeIf(seg -> seg.getId().startsWith(docId));
        }

        // 更新知识库文档数
        kb.setDocumentCount(Math.max(0, kb.getDocumentCount() - 1));
        kb.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }
}
