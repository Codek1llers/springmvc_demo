package com.smartteaching.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security配置
 * 仅用于提供BCryptPasswordEncoder，不启用Web安全功能
 * 认证由JWT Interceptor处理
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * 提供BCrypt密码编码器
     * 用于密码加密和验证
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 配置安全过滤器链
     * 禁用所有默认安全功能，允许所有请求
     * 认证由JwtInterceptor处理
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .anyRequest().permitAll()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            // 禁用默认的HTTP Basic认证
            .httpBasic(httpBasic -> httpBasic.disable())
            // 禁用默认的表单登录
            .formLogin(formLogin -> formLogin.disable())
            // 允许所有HTTP方法
            .headers(headers -> headers.frameOptions().disable());
        return http.build();
    }
}


