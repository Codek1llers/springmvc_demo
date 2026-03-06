package com.smartteaching.repository;

import com.smartteaching.entity.Experiment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExperimentRepository extends JpaRepository<Experiment, Long> {
    List<Experiment> findByCourseId(Long courseId);
    List<Experiment> findByClassEntityId(Long classId);
}

