package com.smartteaching.service;

import com.smartteaching.entity.Course;
import com.smartteaching.entity.SchoolClass;
import com.smartteaching.entity.User;
import com.smartteaching.repository.ClassRepository;
import com.smartteaching.repository.CourseRepository;
import com.smartteaching.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final ClassRepository classRepository;
    private final UserRepository userRepository;

    public CourseService(CourseRepository courseRepository,
                        ClassRepository classRepository,
                        UserRepository userRepository) {
        this.courseRepository = courseRepository;
        this.classRepository = classRepository;
        this.userRepository = userRepository;
    }

    /**
     * 查询课程列表
     */
    public List<Course> list(String name, Long teacherId) {
        if (name != null && !name.isEmpty()) {
            if (teacherId != null) {
                return courseRepository.findByTeacherIdAndNameContaining(teacherId, name);
            } else {
                return courseRepository.findByNameContaining(name);
            }
        } else if (teacherId != null) {
            return courseRepository.findByTeacherId(teacherId);
        } else {
            return courseRepository.findAll();
        }
    }
    
    /**
     * 查询学生的课程列表
     */
    public List<Course> listByStudent(Long studentId) {
        return courseRepository.findByStudentId(studentId);
    }

    /**
     * 根据ID获取课程
     */
    public Course getById(Long id) {
        return courseRepository.findById(id).orElse(null);
    }

    /**
     * 创建课程
     */
    @Transactional
    public Course create(Course course) {
        // 验证课程名称不能为空
        if (course.getName() == null || course.getName().trim().isEmpty()) {
            throw new RuntimeException("课程名称不能为空");
        }

        // 验证教师是否存在
        if (course.getTeacher() == null || course.getTeacher().getId() == null) {
            throw new RuntimeException("必须指定授课教师");
        }

        User teacher = userRepository.findById(course.getTeacher().getId())
                .orElseThrow(() -> new RuntimeException("教师不存在"));
        if (teacher.getRole() != User.UserRole.TEACHER) {
            throw new RuntimeException("只能指定教师作为授课教师");
        }
        course.setTeacher(teacher);

        // 如果指定了关联班级，验证并设置
        if (course.getClasses() != null && !course.getClasses().isEmpty()) {
            for (SchoolClass classEntity : course.getClasses()) {
                if (classEntity.getId() != null) {
                    SchoolClass existingClass = classRepository.findById(classEntity.getId())
                            .orElseThrow(() -> new RuntimeException("班级不存在: " + classEntity.getId()));
                    // 确保班级对象正确关联
                    course.getClasses().set(course.getClasses().indexOf(classEntity), existingClass);
                }
            }
        }

        return courseRepository.save(course);
    }

    /**
     * 更新课程
     */
    @Transactional
    public Course update(Long id, Course course) {
        Course existing = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 更新基本信息
        if (course.getName() != null && !course.getName().trim().isEmpty()) {
            existing.setName(course.getName().trim());
        }
        if (course.getDescription() != null) {
            existing.setDescription(course.getDescription());
        }
        if (course.getSyllabus() != null) {
            existing.setSyllabus(course.getSyllabus());
        }
        if (course.getStatus() != null) {
            existing.setStatus(course.getStatus());
        }

        // 更新授课教师
        if (course.getTeacher() != null && course.getTeacher().getId() != null) {
            User teacher = userRepository.findById(course.getTeacher().getId())
                    .orElseThrow(() -> new RuntimeException("教师不存在"));
            if (teacher.getRole() != User.UserRole.TEACHER) {
                throw new RuntimeException("只能指定教师作为授课教师");
            }
            existing.setTeacher(teacher);
        }

        return courseRepository.save(existing);
    }

    /**
     * 删除课程
     * 删除前需要先解除所有关联关系：班级关联、学生关联等
     */
    @Transactional
    public void delete(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 检查是否有关联的作业、实验、考试等
        // 这里可以添加更多的检查逻辑

        // 1. 移除所有关联的班级（从班级端移除关联）
        if (course.getClasses() != null && !course.getClasses().isEmpty()) {
            // 创建副本避免并发修改异常
            List<SchoolClass> classesCopy = new ArrayList<>(course.getClasses());
            for (SchoolClass classEntity : classesCopy) {
                classEntity.getCourses().removeIf(c -> c.getId().equals(id));
                classRepository.save(classEntity);
            }
        }

        // 2. 清空课程的学生列表（从课程端清除）
        if (course.getStudents() != null && !course.getStudents().isEmpty()) {
            course.getStudents().clear();
            courseRepository.save(course);
        }

        // 3. 最后删除课程本身
        courseRepository.deleteById(id);
    }

    /**
     * 关联班级到课程
     * 注意：由于Course使用mappedBy，关系的拥有方是SchoolClass，所以需要通过SchoolClass来管理关系
     * 关联班级时，自动将该班级的所有学生添加到课程中
     */
    @Transactional
    public void addClass(Long courseId, Long classId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        SchoolClass classEntity = classRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("班级不存在"));

        // 检查是否已经关联（从班级端检查）
        if (classEntity.getCourses().stream().anyMatch(c -> c.getId().equals(courseId))) {
            throw new RuntimeException("班级已经关联到该课程");
        }

        // 由于关系的拥有方是SchoolClass，需要通过SchoolClass来添加
        classEntity.getCourses().add(course);
        classRepository.save(classEntity);
        
        // 自动将班级的所有学生添加到课程中
        if (classEntity.getStudents() != null && !classEntity.getStudents().isEmpty()) {
            for (User student : classEntity.getStudents()) {
                // 检查学生是否已经在课程中
                if (!course.getStudents().stream().anyMatch(s -> s.getId().equals(student.getId()))) {
                    course.getStudents().add(student);
                }
            }
            courseRepository.save(course);
        }
    }

    /**
     * 从课程移除班级
     * 注意：由于Course使用mappedBy，关系的拥有方是SchoolClass，所以需要通过SchoolClass来管理关系
     */
    @Transactional
    public void removeClass(Long courseId, Long classId) {
        SchoolClass classEntity = classRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("班级不存在"));

        // 由于关系的拥有方是SchoolClass，需要通过SchoolClass来移除
        classEntity.getCourses().removeIf(c -> c.getId().equals(courseId));
        classRepository.save(classEntity);
    }

    /**
     * 批量关联班级到课程
     * 前端请求路径: POST /api/courses/{id}/classes/batch
     * 请求体: { classIds: [1, 2, 3] }
     */
    @Transactional
    public String batchAddClasses(Long courseId, List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return "没有班级被选中";
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        int successCount = 0;
        List<String> failedClasses = new java.util.ArrayList<>();

        for (Long classId : classIds) {
            try {
                SchoolClass classEntity = classRepository.findById(classId)
                        .orElseThrow(() -> new RuntimeException("班级不存在 (ID: " + classId + ")"));

                // 检查是否已经关联
                if (classEntity.getCourses().stream().anyMatch(c -> c.getId().equals(courseId))) {
                    failedClasses.add(classEntity.getName() + " - 已关联到该课程");
                    continue;
                }

                // 由于关系的拥有方是SchoolClass，需要通过SchoolClass来添加
                classEntity.getCourses().add(course);
                classRepository.save(classEntity);

                // 自动将班级的所有学生添加到课程中
                if (classEntity.getStudents() != null && !classEntity.getStudents().isEmpty()) {
                    for (User student : classEntity.getStudents()) {
                        // 检查学生是否已经在课程中
                        if (!course.getStudents().stream().anyMatch(s -> s.getId().equals(student.getId()))) {
                            course.getStudents().add(student);
                        }
                    }
                }
                successCount++;
            } catch (Exception e) {
                failedClasses.add("未知错误 (ID: " + classId + "): " + e.getMessage());
            }
        }

        if (successCount > 0) {
            courseRepository.save(course);
        }

        if (failedClasses.isEmpty()) {
            return "成功关联 " + successCount + " 个班级";
        } else {
            return String.format("成功关联 %d 个班级，失败 %d 个。失败详情: %s",
                    successCount, failedClasses.size(), String.join("; ", failedClasses));
        }
    }

    /**
     * 添加学生到课程（单独添加，不通过班级）
     */
    @Transactional
    public void addStudent(Long courseId, Long studentId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("学生不存在"));

        if (student.getRole() != User.UserRole.STUDENT) {
            throw new RuntimeException("只有学生才能添加到课程");
        }

        // 检查是否已经添加
        if (course.getStudents().stream().anyMatch(s -> s.getId().equals(studentId))) {
            throw new RuntimeException("该学生已经添加到该课程");
        }

        course.getStudents().add(student);
        courseRepository.save(course);
    }

    /**
     * 批量添加学生到课程
     */
    @Transactional
    public String batchAddStudents(Long courseId, List<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return "没有学生被选中";
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        int successCount = 0;
        List<String> failedStudents = new java.util.ArrayList<>();

        for (Long studentId : studentIds) {
            try {
                User student = userRepository.findById(studentId)
                        .orElseThrow(() -> new RuntimeException("学生不存在 (ID: " + studentId + ")"));

                if (student.getRole() != User.UserRole.STUDENT) {
                    failedStudents.add(student.getRealName() + "(" + student.getUsername() + ") - 非学生角色");
                    continue;
                }

                // 检查是否已经添加
                if (course.getStudents().stream().anyMatch(s -> s.getId().equals(studentId))) {
                    failedStudents.add(student.getRealName() + "(" + student.getUsername() + ") - 已在课程中");
                    continue;
                }

                course.getStudents().add(student);
                successCount++;
            } catch (Exception e) {
                failedStudents.add("未知错误 (ID: " + studentId + "): " + e.getMessage());
            }
        }

        courseRepository.save(course);

        if (failedStudents.isEmpty()) {
            return "成功添加 " + successCount + " 个学生";
        } else {
            return String.format("成功添加 %d 个学生，失败 %d 个。失败详情: %s",
                    successCount, failedStudents.size(), String.join("; ", failedStudents));
        }
    }

    /**
     * 从课程移除学生
     */
    @Transactional
    public void removeStudent(Long courseId, Long studentId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        course.getStudents().removeIf(s -> s.getId().equals(studentId));
        courseRepository.save(course);
    }
    
    /**
     * 同步班级学生到课程
     * 将所有已关联班级的学生自动添加到课程中
     */
    @Transactional
    public int syncStudentsFromClasses(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));
        
        int addedCount = 0;
        
        // 获取课程关联的所有班级
        if (course.getClasses() != null && !course.getClasses().isEmpty()) {
            for (SchoolClass classEntity : course.getClasses()) {
                // 获取班级中的所有学生
                if (classEntity.getStudents() != null && !classEntity.getStudents().isEmpty()) {
                    for (User student : classEntity.getStudents()) {
                        // 检查学生是否已经在课程中
                        boolean exists = course.getStudents().stream()
                                .anyMatch(s -> s.getId().equals(student.getId()));
                        
                        if (!exists) {
                            course.getStudents().add(student);
                            addedCount++;
                        }
                    }
                }
            }
        }
        
        if (addedCount > 0) {
            courseRepository.save(course);
        }
        
        return addedCount;
    }
}

