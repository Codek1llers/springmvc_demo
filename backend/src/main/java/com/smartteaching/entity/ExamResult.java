package com.smartteaching.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "exam_results")
@Data
@EntityListeners(AuditingEntityListener.class)
public class ExamResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    private Integer totalScore; // 总分
    private Integer obtainedScore; // 得分
    
    @Column(columnDefinition = "TEXT")
    private String subjectiveScores; // JSON格式存储主观题得分，格式: {"0": 5, "2": 8} 键为题目索引，值为得分
    
    private Boolean graded = false; // 是否已批改（有主观题时需要教师批改后才算完成）

    @Column(columnDefinition = "TEXT")
    private String answers; // JSON格式存储答案

    @CreatedDate
    private LocalDateTime submitTime;

    @LastModifiedDate
    private LocalDateTime updateTime;
}




