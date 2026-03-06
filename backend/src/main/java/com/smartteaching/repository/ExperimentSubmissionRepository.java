package com.smartteaching.repository;

import com.smartteaching.entity.ExperimentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExperimentSubmissionRepository extends JpaRepository<ExperimentSubmission, Long> {
    List<ExperimentSubmission> findByExperimentId(Long experimentId);
    List<ExperimentSubmission> findByStudentId(Long studentId);
    
    /**
     * 获取学生对某个实验的所有提交记录
     */
    List<ExperimentSubmission> findByExperimentIdAndStudentId(Long experimentId, Long studentId);
    
    /**
     * 获取学生对某个实验的最新一次提交
     * 按提交时间倒序，取第一条
     */
    @Query("SELECT s FROM ExperimentSubmission s WHERE s.experiment.id = :experimentId AND s.student.id = :studentId ORDER BY s.submitTime DESC LIMIT 1")
    Optional<ExperimentSubmission> findLatestByExperimentIdAndStudentId(Long experimentId, Long studentId);
}




