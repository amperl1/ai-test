package org.example.model;

/**
 * 图像生成请求
 */
public class ImageGenRequest {
    private String prompt;
    private String size = "1024x1024"; // 图像尺寸
    private String quality = "standard"; // 图像质量：standard, hd
    private Integer n = 1; // 生成数量

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getQuality() {
        return quality;
    }

    public void setQuality(String quality) {
        this.quality = quality;
    }

    public Integer getN() {
        return n;
    }

    public void setN(Integer n) {
        this.n = n;
    }
}
