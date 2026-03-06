package com.smartteaching.repository;

import com.smartteaching.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.course.id = :courseId")
    List<Assignment> findByCourseId(@Param("courseId") Long courseId);
    
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.classEntity.id = :classId")
    List<Assignment> findByClassEntityId(@Param("classId") Long classId);
    
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.course.id = :courseId AND a.classEntity.id = :classId")
    List<Assignment> findByCourseIdAndClassId(@Param("courseId") Long courseId, @Param("classId") Long classId);
    
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.deadline < :now")
    List<Assignment> findEndedAssignments(@Param("now") LocalDateTime now);
    
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.teacher.id = :teacherId")
    List<Assignment> findByTeacherId(@Param("teacherId") Long teacherId);
    
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.course.id = :courseId AND a.teacher.id = :teacherId")
    List<Assignment> findByCourseIdAndTeacherId(@Param("courseId") Long courseId, @Param("teacherId") Long teacherId);
    
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.classEntity.id = :classId AND a.teacher.id = :teacherId")
    List<Assignment> findByClassEntityIdAndTeacherId(@Param("classId") Long classId, @Param("teacherId") Long teacherId);
    
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher WHERE a.course.id = :courseId AND a.classEntity.id = :classId AND a.teacher.id = :teacherId")
    List<Assignment> findByCourseIdAndClassIdAndTeacherId(@Param("courseId") Long courseId, @Param("classId") Long classId, @Param("teacherId") Long teacherId);
    
    @Override
    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.teacher")
    List<Assignment> findAll();
}




