package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.entity.Course;
import com.smartteaching.entity.User;
import com.smartteaching.service.CourseService;
import com.smartteaching.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/courses")
public class CourseController {
    @Autowired
    private CourseService courseService;
    @Autowired
    private UserService userService;

    @GetMapping
    public ApiResponse<List<Course>> list(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long teacherId,
            HttpServletRequest request) {
        try {
            // 获取当前用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            // 如果是学生，返回学生的课程列表
            if (currentUser != null && currentUser.getRole() == User.UserRole.STUDENT) {
                List<Course> studentCourses = courseService.listByStudent(currentUser.getId());
                return ApiResponse.success(studentCourses);
            }
            
            // 如果是教师，只返回自己教授的课程
            if (currentUser != null && currentUser.getRole() == User.UserRole.TEACHER) {
                List<Course> teacherCourses = courseService.list(name, currentUser.getId());
                return ApiResponse.success(teacherCourses);
            }
            
            // 管理员使用原有逻辑
            return ApiResponse.success(courseService.list(name, teacherId));
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取课程列表失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<Course> getById(@PathVariable Long id) {
        Course course = courseService.getById(id);
        if (course != null) {
            // 强制加载关联的班级和学生（避免懒加载问题）
            if (course.getClasses() != null) {
                course.getClasses().size();
                // 同时加载每个班级的学生信息和教师信息
                course.getClasses().forEach(classEntity -> {
                    if (classEntity.getStudents() != null) {
                        classEntity.getStudents().size();
                    }
                    if (classEntity.getTeacher() != null) {
                        classEntity.getTeacher().getId(); // 触发加载
                        classEntity.getTeacher().getRealName(); // 确保加载完整信息
                    }
                });
            }
            if (course.getStudents() != null) {
                course.getStudents().size();
            }
            // 确保教师信息也被加载
            if (course.getTeacher() != null) {
                course.getTeacher().getId();
                course.getTeacher().getRealName();
            }
        }
        return ApiResponse.success(course);
    }

    @PostMapping
    public ApiResponse<Course> create(@RequestBody Course course) {
        try {
            Course saved = courseService.create(course);
            return ApiResponse.success(saved);
        } catch (Exception e) {
            return ApiResponse.error("创建失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<Course> update(@PathVariable Long id, HttpServletRequest request, @RequestBody Course course) {
        try {
            // 获取当前用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以编辑课程");
            }
            
            Course existing = courseService.getById(id);
            if (existing == null) {
                return ApiResponse.error("课程不存在");
            }
            
            // 检查是否是课程授课教师
            if (existing.getTeacher() != null && !existing.getTeacher().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只能编辑自己教授的课程");
            }
            
            // 检查课程状态：发布状态和归档状态的课程不能修改
            if (existing.getStatus() == Course.CourseStatus.PUBLISHED) {
                return ApiResponse.error("发布状态的课程不能修改，请先将课程改为草稿状态");
            }
            if (existing.getStatus() == Course.CourseStatus.ARCHIVED) {
                return ApiResponse.error("归档的课程不能修改");
            }
            
            Course updated = courseService.update(id, course);
            return ApiResponse.success(updated);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("更新失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id, HttpServletRequest request) {
        try {
            // 获取当前用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以删除课程");
            }
            
            Course course = courseService.getById(id);
            if (course == null) {
                return ApiResponse.error("课程不存在");
            }
            
            // 检查是否是课程授课教师
            if (course.getTeacher() != null && !course.getTeacher().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只能删除自己教授的课程");
            }
            
            // 检查是否有关联数据（作业、考试、实验等）
            // 注：这里需要根据实际业务决定是否允许删除有关联数据的课程
            // 如果需要检查，可以添加相应的Repository查询
            // 例如：assignmentRepository.countByCourseId(id) > 0
            
            courseService.delete(id);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("删除失败: " + e.getMessage());
        }
    }

    /**
     * 批量关联班级到课程
     * 前端请求: POST /api/courses/{id}/classes/batch
     * 请求体: { classIds: [1, 2, 3] }
     * 注意: 此路由必须在 /{id}/classes/{classId} 之前定义，避免 "batch" 被解析为 classId
     */
    @PostMapping("/{id}/classes/batch")
    public ApiResponse<?> batchAddClasses(@PathVariable Long id, @RequestBody BatchClassRequest request) {
        try {
            String result = courseService.batchAddClasses(id, request.getClassIds());
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 关联班级到课程
     */
    @PostMapping("/{id}/classes/{classId}")
    public ApiResponse<?> addClass(@PathVariable Long id, @PathVariable Long classId) {
        try {
            courseService.addClass(id, classId);
            return ApiResponse.success("班级已关联到课程");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 从课程移除班级
     */
    @DeleteMapping("/{id}/classes/{classId}")
    public ApiResponse<?> removeClass(@PathVariable Long id, @PathVariable Long classId) {
        try {
            courseService.removeClass(id, classId);
            return ApiResponse.success("班级已从课程移除");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 添加学生到课程（单独添加）
     */
    @PostMapping("/{id}/students/{studentId}")
    public ApiResponse<?> addStudent(@PathVariable Long id, @PathVariable Long studentId) {
        try {
            courseService.addStudent(id, studentId);
            return ApiResponse.success("学生已添加到课程");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 批量添加学生到课程
     */
    @PostMapping("/{id}/students/batch-add")
    public ApiResponse<?> batchAddStudents(@PathVariable Long id, @RequestBody List<Long> studentIds) {
        try {
            String result = courseService.batchAddStudents(id, studentIds);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 从课程移除学生
     */
    @DeleteMapping("/{id}/students/{studentId}")
    public ApiResponse<?> removeStudent(@PathVariable Long id, @PathVariable Long studentId) {
        try {
            courseService.removeStudent(id, studentId);
            return ApiResponse.success("学生已从课程移除");
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }
    
    /**
     * 修复数据：同步班级学生到课程
     * 将所有已关联班级的学生自动添加到课程中
     */
    @PostMapping("/{id}/sync-students")
    public ApiResponse<?> syncStudentsFromClasses(@PathVariable Long id) {
        try {
            int count = courseService.syncStudentsFromClasses(id);
            return ApiResponse.success("同步成功，共添加 " + count + " 名学生");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 批量添加班级请求DTO
     * 用于接收前端发送的 { classIds: [...] } 格式的请求体
     */
    public static class BatchClassRequest {
        private List<Long> classIds;

        public List<Long> getClassIds() {
            return classIds;
        }

        public void setClassIds(List<Long> classIds) {
            this.classIds = classIds;
        }
    }
}




