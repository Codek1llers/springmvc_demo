package com.smartteaching.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "questions")
@Data
@EntityListeners(AuditingEntityListener.class)
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Enumerated(EnumType.STRING)
    private QuestionType type;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content; // 题干

    @Column(columnDefinition = "TEXT")
    private String options; // JSON格式存储选项（选择题）

    @Column(columnDefinition = "TEXT", nullable = false)
    private String answer; // 答案

    @Column(columnDefinition = "TEXT")
    private String explanation; // 解析

    @Enumerated(EnumType.STRING)
    private DifficultyLevel difficulty;

    @CreatedDate
    private LocalDateTime createTime;

    @LastModifiedDate
    private LocalDateTime updateTime;

    public enum QuestionType {
        SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE, FILL_BLANK, SHORT_ANSWER
    }

    public enum DifficultyLevel {
        EASY, MEDIUM, HARD
    }
}




