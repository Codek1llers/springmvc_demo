package com.smartteaching.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import com.zaxxer.hikari.HikariConfig;
import javax.sql.DataSource;

@Configuration
public class DatabaseConfig {

    @Bean
    @Primary
    public DataSource dataSource() {
        HikariConfig config = new HikariConfig();
        
        // 从application.yml读取基本配置
        config.setJdbcUrl(System.getProperty("spring.datasource.url", "jdbc:mysql://127.0.0.1:3306/teaching_platform?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"));
        config.setUsername(System.getProperty("spring.datasource.username", "root"));
        config.setPassword(System.getProperty("spring.datasource.password", "123456"));
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");

        // 连接池配置优化
        config.setMaximumPoolSize(20); // 最大连接数
        config.setMinimumIdle(5);      // 最小空闲连接数
        config.setConnectionTimeout(30000); // 连接超时时间（毫秒）
        config.setIdleTimeout(600000); // 空闲连接超时时间（毫秒）
        config.setMaxLifetime(1800000); // 连接最大生存时间（毫秒）
        config.setLeakDetectionThreshold(60000); // 连接泄漏检测阈值（毫秒）

        // 性能优化配置
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("useLocalSessionState", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");
        
        return new HikariDataSource(config);
    }
}