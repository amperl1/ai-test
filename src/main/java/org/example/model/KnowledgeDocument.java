package org.example.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识库文档
 */
public class KnowledgeDocument {
    
    private String id;
    private String knowledgeBaseId;
    private String fileName;
    private String fileType;
    private long fileSize;
    private String fileUrl;
    private String content;
    private List<TextSegment> segments;
    private LocalDateTime uploadTime;
    private LocalDateTime processTime;
    private String status; // UPLOADED, PROCESSING, PROCESSED, FAILED
    private String errorMessage;

    public KnowledgeDocument() {}

    public KnowledgeDocument(String id, String knowledgeBaseId, String fileName, 
                             String fileType, long fileSize) {
        this.id = id;
        this.knowledgeBaseId = knowledgeBaseId;
        this.fileName = fileName;
        this.fileType = fileType;
        this.fileSize = fileSize;
        this.uploadTime = LocalDateTime.now();
        this.status = "UPLOADED";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getKnowledgeBaseId() {
        return knowledgeBaseId;
    }

    public void setKnowledgeBaseId(String knowledgeBaseId) {
        this.knowledgeBaseId = knowledgeBaseId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<TextSegment> getSegments() {
        return segments;
    }

    public void setSegments(List<TextSegment> segments) {
        this.segments = segments;
    }

    public LocalDateTime getUploadTime() {
        return uploadTime;
    }

    public void setUploadTime(LocalDateTime uploadTime) {
        this.uploadTime = uploadTime;
    }

    public LocalDateTime getProcessTime() {
        return processTime;
    }

    public void setProcessTime(LocalDateTime processTime) {
        this.processTime = processTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * 文本片段
     */
    public static class TextSegment {
        private String id;
        private String text;
        private List<Float> embedding;
        private int index;

        public TextSegment() {}

        public TextSegment(String id, String text, int index) {
            this.id = id;
            this.text = text;
            this.index = index;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }

        public List<Float> getEmbedding() {
            return embedding;
        }

        public void setEmbedding(List<Float> embedding) {
            this.embedding = embedding;
        }

        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }
    }
}
