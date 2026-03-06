package com.smartteaching.service;

import com.smartteaching.config.JwtConfig;
import com.smartteaching.dto.LoginRequest;
import com.smartteaching.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class AuthService {
    @Autowired
    private UserService userService;
    @Autowired
    private JwtConfig jwtConfig;
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    
    private static final String LOGIN_FAIL_PREFIX = "login:fail:";
    private static final int MAX_LOGIN_ATTEMPTS = 5; // 最大尝试次数
    private static final long LOCK_DURATION = 30; // 锁定时长（分钟）

    public User login(LoginRequest request) {
        // 检查账户是否被锁定
        String failKey = LOGIN_FAIL_PREFIX + request.getUsername();
        String failCountStr = redisTemplate.opsForValue().get(failKey);
        int failCount = failCountStr != null ? Integer.parseInt(failCountStr) : 0;
        
        if (failCount >= MAX_LOGIN_ATTEMPTS) {
            Long ttl = redisTemplate.getExpire(failKey, TimeUnit.MINUTES);
            throw new RuntimeException("账户已被锁定，请在" + (ttl != null ? ttl : LOCK_DURATION) + "分钟后重试");
        }
        
        // 尝试登录
        User user = userService.login(request);
        if (user == null) {
            // 登录失败，记录失败次数
            failCount++;
            redisTemplate.opsForValue().set(failKey, String.valueOf(failCount), LOCK_DURATION, TimeUnit.MINUTES);
            
            int remainingAttempts = MAX_LOGIN_ATTEMPTS - failCount;
            if (remainingAttempts > 0) {
                throw new RuntimeException("用户名或密码错误，还剩" + remainingAttempts + "次尝试机会");
            } else {
                // 达到最大尝试次数，锁定账户
                userService.lockUser(request.getUsername(), "连续" + MAX_LOGIN_ATTEMPTS + "次密码错误");
                throw new RuntimeException("密码错误次数过多，账户已被锁定" + LOCK_DURATION + "分钟");
            }
        }
        
        // 检查用户账户是否被管理员锁定
        if (user.getLocked() != null && user.getLocked()) {
            throw new RuntimeException("账户已被管理员锁定，原因：" + (user.getLockReason() != null ? user.getLockReason() : "违规操作"));
        }
        
        // 登录成功，清除失败记录
        redisTemplate.delete(failKey);

        // 直接返回User对象
        return user;
    }
    
    public String getUserRole(String username) {
        User user = userService.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        return user.getRole().name();
    }
}




