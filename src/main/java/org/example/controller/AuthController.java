package org.example.controller;

import org.example.model.LoginRequest;
import org.example.model.LoginResponse;
import org.example.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器 - 登录/注册
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtUtil jwtUtil;

    // 模拟用户数据库（实际应使用数据库）
    private static final Map<String, String> USERS = new HashMap<>();
    
    static {
        // 预设账号：admin/admin, user/user
        USERS.put("admin", "admin");
        USERS.put("user", "user");
    }

    public AuthController(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    /**
     * 登录接口
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();

        // 验证用户名密码
        if (username == null || username.isEmpty()) {
            return ResponseEntity.badRequest().body(LoginResponse.fail("用户名不能为空"));
        }
        if (password == null || password.isEmpty()) {
            return ResponseEntity.badRequest().body(LoginResponse.fail("密码不能为空"));
        }

        // 验证用户
        String storedPassword = USERS.get(username);
        if (storedPassword == null) {
            return ResponseEntity.status(401).body(LoginResponse.fail("用户不存在"));
        }
        if (!storedPassword.equals(password)) {
            return ResponseEntity.status(401).body(LoginResponse.fail("密码错误"));
        }

        // 生成 JWT Token
        String token = jwtUtil.generateToken(username);
        
        return ResponseEntity.ok(LoginResponse.success(token, username));
    }

    /**
     * 注册接口（简化版，直接内存存储）
     */
    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@RequestBody LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();

        if (username == null || username.isEmpty()) {
            return ResponseEntity.badRequest().body(LoginResponse.fail("用户名不能为空"));
        }
        if (password == null || password.isEmpty()) {
            return ResponseEntity.badRequest().body(LoginResponse.fail("密码不能为空"));
        }
        if (USERS.containsKey(username)) {
            return ResponseEntity.badRequest().body(LoginResponse.fail("用户名已存在"));
        }

        // 保存用户
        USERS.put(username, password);
        
        // 生成 Token
        String token = jwtUtil.generateToken(username);
        
        return ResponseEntity.ok(LoginResponse.success(token, username));
    }

    /**
     * 验证 Token 接口
     */
    @GetMapping("/verify")
    public ResponseEntity<Map<String, Object>> verifyToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Map<String, Object> result = new HashMap<>();
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            result.put("valid", false);
            result.put("message", "缺少 Token");
            return ResponseEntity.ok(result);
        }

        String token = authHeader.substring(7);
        boolean valid = jwtUtil.validateToken(token);
        
        result.put("valid", valid);
        if (valid) {
            result.put("username", jwtUtil.extractUsername(token));
            result.put("message", "Token 有效");
        } else {
            result.put("message", "Token 无效或已过期");
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Map<String, Object> result = new HashMap<>();
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            result.put("authenticated", false);
            result.put("message", "未登录");
            return ResponseEntity.ok(result);
        }

        String token = authHeader.substring(7);
        if (jwtUtil.validateToken(token)) {
            String username = jwtUtil.extractUsername(token);
            result.put("authenticated", true);
            result.put("username", username);
        } else {
            result.put("authenticated", false);
            result.put("message", "Token 无效");
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 刷新 Token 接口
     * 验证当前 token 有效后，生成新的 token 延长过期时间
     */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(LoginResponse.fail("缺少 Token"));
        }

        String token = authHeader.substring(7);
        
        // 验证当前 token 是否有效
        if (!jwtUtil.validateToken(token)) {
            return ResponseEntity.status(401).body(LoginResponse.fail("Token 已过期或无效"));
        }

        // 提取用户名并生成新 token
        String username = jwtUtil.extractUsername(token);
        String newToken = jwtUtil.generateToken(username);
        
        return ResponseEntity.ok(LoginResponse.success(newToken, username));
    }
}
