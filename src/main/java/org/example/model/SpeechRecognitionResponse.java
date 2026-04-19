package org.example.model;

/**
 * 语音识别响应
 */
public class SpeechRecognitionResponse {
    
    private boolean success;
    private String message;
    private String text;
    private boolean isFinal;
    private long beginTime;
    private long endTime;
    private String model;

    public SpeechRecognitionResponse() {}

    public SpeechRecognitionResponse(boolean success, String message, String text, boolean isFinal) {
        this.success = success;
        this.message = message;
        this.text = text;
        this.isFinal = isFinal;
    }

    public static SpeechRecognitionResponse success(String text, boolean isFinal) {
        return new SpeechRecognitionResponse(true, "识别成功", text, isFinal);
    }

    public static SpeechRecognitionResponse intermediate(String text) {
        SpeechRecognitionResponse response = new SpeechRecognitionResponse();
        response.success = true;
        response.message = "中间结果";
        response.text = text;
        response.isFinal = false;
        return response;
    }

    public static SpeechRecognitionResponse error(String message) {
        return new SpeechRecognitionResponse(false, message, null, false);
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isFinal() {
        return isFinal;
    }

    public void setFinal(boolean isFinal) {
        this.isFinal = isFinal;
    }

    public long getBeginTime() {
        return beginTime;
    }

    public void setBeginTime(long beginTime) {
        this.beginTime = beginTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public void setEndTime(long endTime) {
        this.endTime = endTime;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }
}
