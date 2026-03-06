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
@Table(name = "experiments")
@Data
@EntityListeners(AuditingEntityListener.class)
public class Experiment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne
    @JoinColumn(name = "class_id", nullable = false)
    private SchoolClass classEntity;

    @Column(columnDefinition = "TEXT")
    private String requirement; // 实验要求

    @Column(columnDefinition = "TEXT")
    private String testCases; // JSON格式存储测试用例

    private LocalDateTime deadline; // 截止时间

    @OneToMany(mappedBy = "experiment", cascade = CascadeType.ALL)
    @JsonIgnoreProperties("experiment")
    private List<ExperimentSubmission> submissions;

    @CreatedDate
    private LocalDateTime createTime;

    @LastModifiedDate
    private LocalDateTime updateTime;

    // 判断实验是否已截止
    public boolean isExpired() {
        if (deadline == null) {
            return false;
        }
        return LocalDateTime.now().isAfter(deadline);
    }
}




