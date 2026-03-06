package com.smartteaching.repository;

import com.smartteaching.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassRepository extends JpaRepository<SchoolClass, Long> {

    // 某老师负责的班级
    List<SchoolClass> findByTeacherId(Long teacherId);

    // 按年级查询（精确匹配）
    List<SchoolClass> findByGrade(String grade);

    // 按专业查询（精确匹配）
    List<SchoolClass> findByMajor(String major);

    // ⭐ 判断学生是否已分班（核心）
    boolean existsByStudents_Id(Long studentId);

    // ⭐ 查询学生所在班级
    SchoolClass findByStudents_Id(Long studentId);

    // （可选）多条件组合
    List<SchoolClass> findByTeacherIdAndGradeAndMajor(
            Long teacherId,
            String grade,
            String major
    );

    // 模糊搜索：按专业（支持部分匹配）
    List<SchoolClass> findByMajorContaining(String major);

    // 模糊搜索：按年级（支持部分匹配）
    List<SchoolClass> findByGradeContaining(String grade);

    // 模糊搜索：按班级名称（支持部分匹配）
    List<SchoolClass> findByNameContaining(String name);

    // 综合模糊搜索：专业、年级、班级名称
    @Query("SELECT c FROM SchoolClass c " +
           "WHERE (:keyword IS NULL OR :keyword = '' OR " +
           "       c.name LIKE %:keyword% OR " +
           "       c.major LIKE %:keyword% OR " +
           "       c.grade LIKE %:keyword%)")
    List<SchoolClass> searchByKeyword(@Param("keyword") String keyword);
}




