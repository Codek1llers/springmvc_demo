package com.smartteaching.repository;

import com.smartteaching.entity.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByCourseId(Long courseId);
    List<Exam> findByClassEntityId(Long classId);
    @Query("SELECT e FROM Exam e WHERE e.startTime > :now")
    List<Exam> findNotStartedExams(@Param("now") LocalDateTime now);
    @Query("SELECT e FROM Exam e WHERE e.startTime <= :now AND e.endTime >= :now")
    List<Exam> findInProgressExams(@Param("now") LocalDateTime now);
    @Query("SELECT e FROM Exam e WHERE e.endTime < :now")
    List<Exam> findEndedExams(@Param("now") LocalDateTime now);
}




