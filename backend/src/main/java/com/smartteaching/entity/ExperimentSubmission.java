package com.smartteaching.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "experiment_submissions")
@Data
@EntityListeners(AuditingEntityListener.class)
public class ExperimentSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "experiment_id", nullable = false)
    @JsonIgnoreProperties("submissions")
    private Experiment experiment;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(columnDefinition = "TEXT")
    private String code; // 学生提交的代码
    
    private String language; // 编程语言（java, python, cpp, javascript等）

    @Column(columnDefinition = "TEXT")
    private String compileResult; // 编译结果

    @Column(columnDefinition = "TEXT")
    private String executionResult; // 执行结果

    @Column(columnDefinition = "TEXT")
    private String testResult; // 测试结果

    @Enumerated(EnumType.STRING)
    private SubmissionStatus status;

    @CreatedDate
    private LocalDateTime submitTime;

    @LastModifiedDate
    private LocalDateTime updateTime;

    public enum SubmissionStatus {
        SUBMITTED, COMPILING, COMPILE_ERROR, EXECUTING, EXECUTION_ERROR, TESTING, PASSED, FAILED
    }
}




