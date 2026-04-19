package org.example.model;

/**
 * 语音合成请求
 */
public class TtsRequest {
    private String text;
    private String voice = "alloy"; // 默认音色
    private String format = "mp3";  // 音频格式：mp3, wav, pcm

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getVoice() {
        return voice;
    }

    public void setVoice(String voice) {
        this.voice = voice;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }
}
