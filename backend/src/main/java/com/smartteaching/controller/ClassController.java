package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.entity.SchoolClass;
import com.smartteaching.repository.ClassRepository;
import com.smartteaching.service.ClassService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/classes")
public class ClassController {

    @Autowired
    private ClassRepository classRepository;

    @Autowired
    private ClassService classService;

    @GetMapping
    public ApiResponse<List<SchoolClass>> list(
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String major) {

        List<SchoolClass> classes;

        if (teacherId != null) {
            classes = classRepository.findByTeacherId(teacherId);
        } else {
            // 先获取所有班级
            classes = classRepository.findAll();
            
            // 如果有年级条件，进行模糊过滤（支持部分匹配）
            if (grade != null && !grade.trim().isEmpty()) {
                String gradeKeyword = grade.trim();
                final String gradeSearch = gradeKeyword.toLowerCase();
                classes = classes.stream()
                        .filter(c -> {
                            if (c.getGrade() == null || c.getGrade().trim().isEmpty()) {
                                return false;
                            }
                            return c.getGrade().toLowerCase().contains(gradeSearch);
                        })
                        .collect(Collectors.toList());
            }
            
            // 如果有专业条件，进行模糊过滤（支持部分匹配）
            if (major != null && !major.trim().isEmpty()) {
                String majorKeyword = major.trim();
                final String majorSearch = majorKeyword.toLowerCase();
                classes = classes.stream()
                        .filter(c -> {
                            if (c.getMajor() == null || c.getMajor().trim().isEmpty()) {
                                return false;
                            }
                            return c.getMajor().toLowerCase().contains(majorSearch);
                        })
                        .collect(Collectors.toList());
            }
        }

        // 过滤掉没有班级名称或专业的班级
        classes = classes.stream()
                .filter(c -> c.getName() != null && !c.getName().trim().isEmpty())
                .filter(c -> c.getMajor() != null && !c.getMajor().trim().isEmpty())
                .collect(Collectors.toList());

        return ApiResponse.success(classes);
    }
    @PostMapping
    public ApiResponse<SchoolClass> create(
            @RequestBody SchoolClass classEntity,
            @RequestHeader("Authorization") String token) {
        try {
            SchoolClass saved = classService.create(classEntity, token);
            return ApiResponse.success(saved);
        } catch (Exception e) {
            return ApiResponse.error("创建失败: " + e.getMessage());
        }
    }

    /**
     * 批量添加学生到班级（必须在 /{id} 之前，避免路由冲突）
     */
    @PostMapping("/{id}/students/batch")
    public ApiResponse<?> batchAddStudents(
            @PathVariable Long id,
            @RequestBody List<Long> studentIds) {
        try {
            classService.batchAddStudents(id, studentIds);
            return ApiResponse.success("学生已批量添加到班级");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 通过学号添加学生到班级（必须在 /{id} 之前，避免路由冲突）
     */
    @PostMapping("/{id}/students/by-student-id")
    public ApiResponse<?> addStudentByStudentId(
            @PathVariable Long id,
            @RequestParam String studentId) {
        try {
            classService.addStudentByStudentId(id, studentId);
            return ApiResponse.success("学生已加入班级");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/students/{studentId}")
    public ApiResponse<?> addStudent(
            @PathVariable Long id,
            @PathVariable Long studentId) {
        try {
            classService.addStudent(id, studentId);
            return ApiResponse.success("学生已加入班级");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}/students/{studentId}")
    public ApiResponse<?> removeStudent(
            @PathVariable Long id,
            @PathVariable Long studentId) {
        try {
            classService.removeStudent(id, studentId);
            return ApiResponse.success("学生已移除");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<SchoolClass> getById(@PathVariable Long id) {
        SchoolClass schoolClass = classRepository.findById(id).orElse(null);
        if (schoolClass != null) {
            // 强制加载students和courses（避免懒加载问题）
            schoolClass.getStudents().size();
            schoolClass.getCourses().size();
        }
        return ApiResponse.success(schoolClass);
    }

    @PutMapping("/{id}")
    public ApiResponse<SchoolClass> update(
            @PathVariable Long id, 
            @RequestBody SchoolClass classEntity,
            @RequestHeader("Authorization") String token) {
        try {
            SchoolClass updated = classService.update(id, classEntity, token);
            return ApiResponse.success(updated);
        } catch (Exception e) {
            return ApiResponse.error("更新失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "false") boolean force,
            @RequestHeader("Authorization") String token) {
        try {
            classService.delete(id, force, token);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            return ApiResponse.error("删除失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/delete-info")
    public ApiResponse<?> getDeleteInfo(
            @PathVariable Long id,
            @RequestHeader("Authorization") String token) {
        try {
            return ApiResponse.success(classService.getDeleteInfo(id, token));
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }
}