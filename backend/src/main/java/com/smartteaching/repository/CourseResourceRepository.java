package com.smartteaching.repository;

import com.smartteaching.entity.CourseResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseResourceRepository extends JpaRepository<CourseResource, Long> {
    List<CourseResource> findByCourseIdOrderByUploadTimeDesc(Long courseId);
    
    List<CourseResource> findByUploaderId(Long uploaderId);
    
    List<CourseResource> findByCourseIdAndResourceType(Long courseId, CourseResource.ResourceType resourceType);
}
