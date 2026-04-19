package org.example.controller;

import org.example.model.*;
import org.example.service.KnowledgeBaseService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识库控制器
 */
@RestController
@RequestMapping("/ai/knowledge-base")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    /**
     * 创建知识库
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createKnowledgeBase(
            @RequestBody Map<String, String> request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            String name = request.get("name");
            String description = request.get("description");
            String owner = extractUsername(authHeader);
            
            if (name == null || name.isEmpty()) {
                result.put("success", false);
                result.put("message", "知识库名称不能为空");
                return ResponseEntity.badRequest().body(result);
            }
            
            KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(name, description, owner);
            
            result.put("success", true);
            result.put("data", kb);
            result.put("message", "知识库创建成功");
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "创建失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 获取知识库列表
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listKnowledgeBases(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            String owner = extractUsername(authHeader);
            List<KnowledgeBase> list = knowledgeBaseService.listKnowledgeBases(owner);
            
            result.put("success", true);
            result.put("data", list);
            result.put("count", list.size());
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取列表失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 获取知识库详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getKnowledgeBase(@PathVariable String id) {
        Map<String, Object> result = new HashMap<>();
        
        KnowledgeBase kb = knowledgeBaseService.getKnowledgeBase(id);
        if (kb == null) {
            result.put("success", false);
            result.put("message", "知识库不存在");
            return ResponseEntity.status(404).body(result);
        }
        
        result.put("success", true);
        result.put("data", kb);
        
        return ResponseEntity.ok(result);
    }

    /**
     * 删除知识库
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteKnowledgeBase(
            @PathVariable String id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            knowledgeBaseService.deleteKnowledgeBase(id);
            result.put("success", true);
            result.put("message", "知识库删除成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 上传文档
     */
    @PostMapping("/{id}/upload")
    public ResponseEntity<Map<String, Object>> uploadDocument(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            String owner = extractUsername(authHeader);
            
            if (file.isEmpty()) {
                result.put("success", false);
                result.put("message", "文件不能为空");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 检查文件类型
            String fileName = file.getOriginalFilename();
            if (fileName == null || !isSupportedFileType(fileName)) {
                result.put("success", false);
                result.put("message", "不支持的文件类型，支持: txt, md, json, xml, csv");
                return ResponseEntity.badRequest().body(result);
            }
            
            KnowledgeDocument document = knowledgeBaseService.uploadDocument(id, file, owner);
            
            result.put("success", true);
            result.put("data", document);
            result.put("message", "文件上传成功，正在处理中...");
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "上传失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 搜索知识库
     */
    @PostMapping("/search")
    public ResponseEntity<Map<String, Object>> search(@RequestBody SearchRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            if (request.getQuery() == null || request.getQuery().isEmpty()) {
                result.put("success", false);
                result.put("message", "搜索内容不能为空");
                return ResponseEntity.badRequest().body(result);
            }
            
            List<SearchResult> results = knowledgeBaseService.search(request);
            
            result.put("success", true);
            result.put("data", results);
            result.put("count", results.size());
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "搜索失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 删除文档
     */
    @DeleteMapping("/document/{docId}")
    public ResponseEntity<Map<String, Object>> deleteDocument(
            @PathVariable String docId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            String owner = extractUsername(authHeader);
            knowledgeBaseService.deleteDocument(docId, owner);
            
            result.put("success", true);
            result.put("message", "文档删除成功");
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * 从 Authorization 头中提取用户名
     */
    private String extractUsername(String authHeader) {
        // 简化处理，实际应从 JWT Token 中解析
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            // 这里简化处理，返回一个默认用户
            // 实际应从 Token 中解析用户名
            return "user";
        }
        return "anonymous";
    }

    /**
     * 检查是否支持的文件类型
     */
    private boolean isSupportedFileType(String fileName) {
        String lower = fileName.toLowerCase();
        return lower.endsWith(".txt") || 
               lower.endsWith(".md") || 
               lower.endsWith(".json") || 
               lower.endsWith(".xml") || 
               lower.endsWith(".csv");
    }
}
