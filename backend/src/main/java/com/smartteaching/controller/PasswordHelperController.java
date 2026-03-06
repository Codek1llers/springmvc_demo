package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.util.PasswordUtil;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 密码辅助工具Controller
 * 用于生成密码哈希值，仅用于开发调试
 * 生产环境应该删除或禁用此Controller
 */
@RestController
@RequestMapping("/dev/password")
public class PasswordHelperController {
    
    /**
     * 生成密码哈希值
     * GET /api/dev/password/generate?password=admin123456
     */
    @GetMapping("/generate")
    public ApiResponse<Map<String, String>> generateHash(@RequestParam String password) {
        String hash = PasswordUtil.encode(password);
        
        Map<String, String> result = new HashMap<>();
        result.put("password", password);
        result.put("hash", hash);
        result.put("sql", "UPDATE users SET password = '" + hash + "' WHERE username = 'admin';");
        
        return ApiResponse.success(result);
    }
    
    /**
     * 验证密码是否匹配
     * POST /api/dev/password/verify
     * Body: {"password": "admin123456", "hash": "$2a$10$..."}
     */
    @PostMapping("/verify")
    public ApiResponse<Map<String, Object>> verifyPassword(@RequestBody Map<String, String> request) {
        String password = request.get("password");
        String hash = request.get("hash");
        
        boolean matches = PasswordUtil.matches(password, hash);
        
        Map<String, Object> result = new HashMap<>();
        result.put("password", password);
        result.put("hash", hash);
        result.put("matches", matches);
        
        return ApiResponse.success(result);
    }
}



