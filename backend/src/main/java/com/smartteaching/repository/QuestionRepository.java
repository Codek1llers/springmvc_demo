package com.smartteaching.repository;

import com.smartteaching.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByCourseId(Long courseId);
    List<Question> findByCourseIdAndType(Long courseId, Question.QuestionType type);
    List<Question> findByCourseIdAndDifficulty(Long courseId, Question.DifficultyLevel difficulty);
    List<Question> findByCourseIdAndTypeAndDifficulty(Long courseId, Question.QuestionType type, Question.DifficultyLevel difficulty);
    List<Question> findByType(Question.QuestionType type);
    List<Question> findByDifficulty(Question.DifficultyLevel difficulty);
    List<Question> findByTypeAndDifficulty(Question.QuestionType type, Question.DifficultyLevel difficulty);
}




