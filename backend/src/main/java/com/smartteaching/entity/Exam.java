package com.smartteaching.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "exams")
@Data
@EntityListeners(AuditingEntityListener.class)
public class Exam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne
    @JoinColumn(name = "course_id", nullable = false)
    @JsonIgnoreProperties({"chapters", "classes", "questions", "assignments", "experiments", "exams"})
    private Course course;

    @ManyToOne
    @JoinColumn(name = "class_id", nullable = false)
    @JsonIgnoreProperties({"course", "students", "assignments", "experiments", "exams"})
    private SchoolClass classEntity;

    @Column(nullable = false)
    private Integer duration; // 时长（分钟）

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    private ExamStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExamType examType = ExamType.REGULAR; // 考试类型，默认为常规测验

    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<ExamQuestion> examQuestions;

    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL)
    @JsonIgnoreProperties({"exam", "student"})
    private List<ExamResult> results;

    @CreatedDate
    private LocalDateTime createTime;

    @LastModifiedDate
    private LocalDateTime updateTime;

    public enum ExamStatus {
        NOT_STARTED, IN_PROGRESS, ENDED
    }

    public enum ExamType {
        REGULAR,   // 常规测验
        MIDTERM,   // 期中考试
        FINAL,     // 期末考试
        MAKEUP     // 补考
    }
}




