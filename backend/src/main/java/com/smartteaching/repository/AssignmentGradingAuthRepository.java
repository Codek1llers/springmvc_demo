package com.smartteaching.repository;

import com.smartteaching.entity.AssignmentGradingAuth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentGradingAuthRepository extends JpaRepository<AssignmentGradingAuth, Long> {
    // 查找某个作业的所有授权记录
    List<AssignmentGradingAuth> findByAssignmentId(Long assignmentId);
    
    // 查找某个老师被授权的所有作业
    List<AssignmentGradingAuth> findByTeacherId(Long teacherId);
    
    // 检查某个老师是否有权限批改某个作业
    Optional<AssignmentGradingAuth> findByAssignmentIdAndTeacherId(Long assignmentId, Long teacherId);
    
    // 删除某个作业的所有授权记录
    void deleteByAssignmentId(Long assignmentId);
}
