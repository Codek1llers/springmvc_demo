package com.smartteaching.repository;

import com.smartteaching.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByTeacherId(Long teacherId);
    List<Course> findByNameContaining(String name);
    @Query("SELECT c FROM Course c WHERE c.teacher.id = :teacherId AND c.name LIKE %:name%")
    List<Course> findByTeacherIdAndNameContaining(@Param("teacherId") Long teacherId, @Param("name") String name);
    
    /**
     * 查询学生的所有课程（通过直接添加或通过班级）
     */
    @Query("SELECT DISTINCT c FROM Course c " +
           "LEFT JOIN c.students s " +
           "LEFT JOIN c.classes cl " +
           "LEFT JOIN cl.students cls " +
           "WHERE s.id = :studentId OR cls.id = :studentId")
    List<Course> findByStudentId(@Param("studentId") Long studentId);
}




