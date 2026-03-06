package com.smartteaching.scheduler;

import com.smartteaching.entity.Course;
import com.smartteaching.repository.CourseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程自动归档定时任务
 * 每天凌晨2点检查是否有到期需要归档的课程
 */
@Component
public class CourseArchiveScheduler {

    private static final Logger logger = LoggerFactory.getLogger(CourseArchiveScheduler.class);

    private final CourseRepository courseRepository;

    public CourseArchiveScheduler(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    /**
     * 每天凌晨2点执行自动归档任务
     * cron表达式: 秒 分 时 日 月 周
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void archiveExpiredCourses() {
        logger.info("开始执行课程自动归档任务...");
        
        LocalDateTime now = LocalDateTime.now();
        
        // 查询所有已发布且设置了归档时间且归档时间已到的课程
        List<Course> courses = courseRepository.findAll();
        
        int archivedCount = 0;
        for (Course course : courses) {
            // 只处理已发布的课程
            if (course.getStatus() != Course.CourseStatus.PUBLISHED) {
                continue;
            }
            
            // 检查是否设置了归档时间且已到期
            if (course.getArchiveTime() != null && course.getArchiveTime().isBefore(now)) {
                course.setStatus(Course.CourseStatus.ARCHIVED);
                courseRepository.save(course);
                archivedCount++;
                logger.info("课程已自动归档: {} (ID: {}), 归档时间: {}", 
                    course.getName(), course.getId(), course.getArchiveTime());
            }
        }
        
        logger.info("课程自动归档任务完成，本次归档课程数量: {}", archivedCount);
    }

    /**
     * 手动触发归档任务（用于测试）
     */
    public void manualArchive() {
        logger.info("手动触发课程归档任务");
        archiveExpiredCourses();
    }
}
