package com.smartteaching.controller;

import com.smartteaching.config.JwtUtil;
import com.smartteaching.config.SecurityEnhancementConfig;
import com.smartteaching.dto.ApiResponse;
import com.smartteaching.dto.LoginRequest;
import com.smartteaching.dto.RegisterRequest;
import com.smartteaching.entity.User;
import com.smartteaching.service.AuthService;
import com.smartteaching.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private AuthService authService;
    @Autowired
    private UserService userService;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private StringRedisTemplate redisTemplate;

    @PostMapping("/login")
    public ApiResponse<?> login(HttpServletRequest httpRequest, @RequestBody LoginRequest request) {
        try {
            String clientIp = getClientIpAddress(httpRequest);
            
            // 尝试登录
            Object loginResult = authService.login(request);
            
            // 生成刷新令牌并存储到Redis
            String refreshToken = jwtUtil.generateRefreshToken(request.getUsername());
            String role = authService.getUserRole(request.getUsername());
            String accessToken = jwtUtil.generateToken(request.getUsername(), role);
            
            // 将刷新令牌存储到Redis，设置过期时间
            redisTemplate.opsForValue().set("refresh_token:" + request.getUsername(), refreshToken, 7, TimeUnit.DAYS);
            
            // 返回访问令牌和刷新令牌
            LoginResponse response = new LoginResponse();
            response.setAccessToken(accessToken);
            response.setRefreshToken(refreshToken);
            response.setUser(loginResult);
            
            return ApiResponse.success(response);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @PostMapping("/teacher/register")
    public ApiResponse<?> registerTeacher(@RequestBody RegisterRequest request) {
        try {
            System.out.println("收到教师注册请求 - 用户名: " + request.getUsername());
            User user = userService.registerTeacher(request);
            System.out.println("教师注册成功 - 用户ID: " + user.getId());
            return ApiResponse.success(user);
        } catch (Exception e) {
            System.err.println("教师注册失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error(e.getMessage());
        }
    }
    
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            // 处理多个IP地址的情况，取第一个非unknown的有效IP
            int index = xForwardedFor.indexOf(",");
            if (index != -1) {
                return xForwardedFor.substring(0, index).trim();
            } else {
                return xForwardedFor.trim();
            }
        }
        
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp.trim();
        }
        
        return request.getRemoteAddr();
    }
    
    // 登录响应类
    public static class LoginResponse {
        private String accessToken;
        private String refreshToken;
        private Object user;
        
        public String getAccessToken() {
            return accessToken;
        }
        public void setAccessToken(String accessToken) {
            this.accessToken = accessToken;
        }
        public String getRefreshToken() {
            return refreshToken;
        }
        public void setRefreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
        }
        public Object getUser() {
            return user;
        }
        public void setUser(Object user) {
            this.user = user;
        }
    }
}




