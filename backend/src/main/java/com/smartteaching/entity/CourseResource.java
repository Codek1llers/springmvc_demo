package com.smartteaching.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "course_resources")
@Data
@EntityListeners(AuditingEntityListener.class)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class CourseResource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "course_id", nullable = false)
    @JsonIgnoreProperties({"classes", "students", "assignments", "resources"})
    private Course course;

    @Column(nullable = false)
    private String fileName; // 文件名

    @Column(nullable = false)
    private String fileUrl; // 文件URL

    @Column
    private Long fileSize; // 文件大小（字节）

    @Column
    private String fileType; // 文件类型（pdf, doc, ppt, video等）

    @Column(columnDefinition = "TEXT")
    private String description; // 资源描述

    @Enumerated(EnumType.STRING)
    private ResourceType resourceType; // 资源类型

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "uploader_id", nullable = false)
    @JsonIgnoreProperties({"password", "courses", "classes"})
    private User uploader; // 上传者（教师）

    @CreatedDate
    private LocalDateTime uploadTime;

    private Integer downloadCount = 0; // 下载次数

    public enum ResourceType {
        DOCUMENT,    // 文档（PDF、Word、PPT等）
        VIDEO,       // 视频
        AUDIO,       // 音频
        IMAGE,       // 图片
        CODE,        // 代码文件
        OTHER        // 其他
    }
}
