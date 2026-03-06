package com.smartteaching.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "assignment_submissions")
@Data
@EntityListeners(AuditingEntityListener.class)
public class AssignmentSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(columnDefinition = "TEXT")
    private String content; // 提交内容

    @Column(columnDefinition = "TEXT")
    private String attachments; // 附件URL列表，JSON格式存储

    private Integer score; // 0-100分
    private String comment; // 评语

    @Enumerated(EnumType.STRING)
    private SubmissionStatus status;

    @CreatedDate
    private LocalDateTime submitTime;

    @LastModifiedDate
    private LocalDateTime updateTime;

    public enum SubmissionStatus {
        SUBMITTED,    // 已提交
        GRADED,       // 已批改
        REJECTED      // 已退回（老师打回，学生可以重新提交）
    }
}




