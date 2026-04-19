package org.example.model;

/**
 * 搜索结果
 */
public class SearchResult {
    
    private String segmentId;
    private String text;
    private String documentId;
    private String documentName;
    private double score;
    private int segmentIndex;

    public SearchResult() {}

    public SearchResult(String segmentId, String text, String documentId, 
                        String documentName, double score, int segmentIndex) {
        this.segmentId = segmentId;
        this.text = text;
        this.documentId = documentId;
        this.documentName = documentName;
        this.score = score;
        this.segmentIndex = segmentIndex;
    }

    public String getSegmentId() {
        return segmentId;
    }

    public void setSegmentId(String segmentId) {
        this.segmentId = segmentId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public int getSegmentIndex() {
        return segmentIndex;
    }

    public void setSegmentIndex(int segmentIndex) {
        this.segmentIndex = segmentIndex;
    }
}
