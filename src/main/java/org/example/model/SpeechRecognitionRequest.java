package org.example.model;

/**
 * 语音识别请求
 */
public class SpeechRecognitionRequest {
    
    /**
     * 模型名称：paraformer-v1 或 paraformer-v2
     */
    private String model = "paraformer-v2";
    
    /**
     * 音频格式：pcm
     */
    private String format = "pcm";
    
    /**
     * 采样率：16000
     */
    private Integer sampleRate = 16000;
    
    /**
     * 是否启用中间结果
     */
    private Boolean enableIntermediateResult = true;
    
    /**
     * 是否启用标点符号
     */
    private Boolean enablePunctuation = true;

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public Integer getSampleRate() {
        return sampleRate;
    }

    public void setSampleRate(Integer sampleRate) {
        this.sampleRate = sampleRate;
    }

    public Boolean getEnableIntermediateResult() {
        return enableIntermediateResult;
    }

    public void setEnableIntermediateResult(Boolean enableIntermediateResult) {
        this.enableIntermediateResult = enableIntermediateResult;
    }

    public Boolean getEnablePunctuation() {
        return enablePunctuation;
    }

    public void setEnablePunctuation(Boolean enablePunctuation) {
        this.enablePunctuation = enablePunctuation;
    }
}
