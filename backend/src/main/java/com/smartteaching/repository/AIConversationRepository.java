package com.smartteaching.repository;

import com.smartteaching.entity.AIConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AIConversationRepository extends JpaRepository<AIConversation, Long> {
    List<AIConversation> findByStudentId(Long studentId);
    List<AIConversation> findByStudentIdAndCourseId(Long studentId, Long courseId);
    List<AIConversation> findByStudent_Id(Long studentId);
    List<AIConversation> findByStudent_IdAndCourse_Id(Long studentId, Long courseId);
}

