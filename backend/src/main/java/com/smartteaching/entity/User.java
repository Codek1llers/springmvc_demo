package com.smartteaching.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "users",
    indexes = {
        @Index(name = "idx_username", columnList = "username"),
        @Index(name = "idx_role", columnList = "role"),
        @Index(name = "idx_student_id", columnList = "studentId"),
        @Index(name = "idx_teacher_id", columnList = "teacherId"),
        @Index(name = "idx_locked", columnList = "locked"),
        @Index(name = "idx_create_time", columnList = "createTime")
    }
)
@Data
@EntityListeners(AuditingEntityListener.class)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private UserRole role;

    @Column(length = 50)
    private String realName;
    
    @Column(length = 100, unique = true)
    private String email;
    
    @Column(length = 20)
    private String phone;
    
    @Column(length = 20, unique = true)
    private String studentId; // 学号（学生专用）
    
    @Column(length = 20, unique = true)
    private String teacherId; // 工号（教师专用）
    
    // 账户锁定相关字段
    @Column(name = "locked", nullable = false)
    private Boolean locked = false; // 账户是否被锁定
    
    @Column(name = "locked_time")
    private LocalDateTime lockedTime; // 锁定时间
    
    @Column(name = "lock_reason", length = 255)
    private String lockReason; // 锁定原因

    @CreatedDate
    @Column(name = "create_time")
    private LocalDateTime createTime;

    @LastModifiedDate
    @Column(name = "update_time")
    private LocalDateTime updateTime;

    public enum UserRole {
        ADMIN, TEACHER, STUDENT
    }
}




