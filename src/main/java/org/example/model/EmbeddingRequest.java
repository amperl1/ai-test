package org.example.model;

import java.util.List;

/**
 * 文本嵌入请求
 */
public class EmbeddingRequest {
    private String input;           // 单条文本输入
    private List<String> inputs;    // 批量文本输入
    private String encodingFormat = "float"; // 编码格式：float, base64

    public String getInput() {
        return input;
    }

    public void setInput(String input) {
        this.input = input;
    }

    public List<String> getInputs() {
        return inputs;
    }

    public void setInputs(List<String> inputs) {
        this.inputs = inputs;
    }

    public String getEncodingFormat() {
        return encodingFormat;
    }

    public void setEncodingFormat(String encodingFormat) {
        this.encodingFormat = encodingFormat;
    }
}
