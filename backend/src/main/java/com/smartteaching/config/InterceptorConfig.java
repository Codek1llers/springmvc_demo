package com.smartteaching.config;

import com.smartteaching.interceptor.JwtInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class InterceptorConfig implements WebMvcConfigurer {
    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/auth/login", 
                        "/auth/register", 
                        "/auth/teacher/register",
                        "/questions/import-template",
                        "/users/import-template",
                        "/assignments/files/*.*",  // 放行作业文件下载
                        "/course-resources/download/**"  // 放行课程资源下载
                );
    }
}




