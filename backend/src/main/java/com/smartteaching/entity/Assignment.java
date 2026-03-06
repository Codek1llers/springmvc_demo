package com.smartteaching.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "assignments",
    indexes = {
        @Index(name = "idx_assignment_course_id", columnList = "course_id"),
        @Index(name = "idx_assignment_class_id", columnList = "class_id"),
        @Index(name = "idx_assignment_deadline", columnList = "deadline"),
        @Index(name = "idx_assignment_status", columnList = "status"),
        @Index(name = "idx_assignment_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_assignment_create_time", columnList = "create_time")
    }
)
@Data
@EntityListeners(AuditingEntityListener.class)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description; // 作业要求

    @ManyToOne(fetch = FetchType.LAZY) // 优化为LAZY加载
    @JoinColumn(name = "course_id", nullable = false)
    @JsonIgnoreProperties({"classes", "students", "assignments"})
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY) // 优化为LAZY加载
    @JoinColumn(name = "class_id", nullable = false)
    @JsonIgnoreProperties({"courses", "students", "assignments"})
    private SchoolClass classEntity;

    @Column(nullable = false)
    private LocalDateTime deadline;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AssignmentStatus status;

    @OneToMany(mappedBy = "assignment", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnoreProperties({"assignment"})
    private List<AssignmentSubmission> submissions;

    @ManyToOne(fetch = FetchType.LAZY) // 优化为LAZY加载
    @JoinColumn(name = "teacher_id", nullable = true)
    @JsonIgnoreProperties({"password", "courses", "classes"})
    private User teacher; // 作业创建者（发布者）

    @CreatedDate
    @Column(name = "create_time")
    private LocalDateTime createTime;

    @LastModifiedDate
    @Column(name = "update_time")
    private LocalDateTime updateTime;

    public enum AssignmentStatus {
        NOT_STARTED, IN_PROGRESS, ENDED
    }
}




