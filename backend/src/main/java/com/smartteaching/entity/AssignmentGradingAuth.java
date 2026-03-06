package com.smartteaching.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 作业批改授权实体
 * 用于记录哪些老师有权限批改某个作业
 */
@Entity
@Table(name = "assignment_grading_auths", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"assignment_id", "teacher_id"}))
@Data
@EntityListeners(AuditingEntityListener.class)
public class AssignmentGradingAuth {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;

    @ManyToOne
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher; // 被授权的老师

    @ManyToOne
    @JoinColumn(name = "authorized_by", nullable = false)
    private User authorizedBy; // 授权人（作业创建者）

    @CreatedDate
    private LocalDateTime createTime;
}
