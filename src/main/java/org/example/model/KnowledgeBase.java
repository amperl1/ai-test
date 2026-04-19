package org.example.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识库
 */
public class KnowledgeBase {
    
    private String id;
    private String name;
    private String description;
    private String owner;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private int documentCount;
    private List<KnowledgeDocument> documents;

    public KnowledgeBase() {}

    public KnowledgeBase(String id, String name, String description, String owner) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.owner = owner;
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
        this.documentCount = 0;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public int getDocumentCount() {
        return documentCount;
    }

    public void setDocumentCount(int documentCount) {
        this.documentCount = documentCount;
    }

    public List<KnowledgeDocument> getDocuments() {
        return documents;
    }

    public void setDocuments(List<KnowledgeDocument> documents) {
        this.documents = documents;
    }
}
