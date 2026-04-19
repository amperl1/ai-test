package org.example.model;

/**
 * 登录响应
 */
public class LoginResponse {
    private boolean success;
    private String message;
    private String token;
    private String username;

    public LoginResponse() {}

    public LoginResponse(boolean success, String message, String token, String username) {
        this.success = success;
        this.message = message;
        this.token = token;
        this.username = username;
    }

    public static LoginResponse success(String token, String username) {
        return new LoginResponse(true, "登录成功", token, username);
    }

    public static LoginResponse fail(String message) {
        return new LoginResponse(false, message, null, null);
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

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
