package com.smartteaching.service;

import com.smartteaching.config.JwtUtil;
import com.smartteaching.entity.SchoolClass;
import com.smartteaching.entity.User;
import com.smartteaching.repository.ClassRepository;
import com.smartteaching.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClassService {

    private final ClassRepository classRepository;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    public ClassService(ClassRepository classRepository,
                        UserRepository userRepository,
                        JwtUtil jwtUtil) {
        this.classRepository = classRepository;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 从token中获取当前用户
     */
    private User getCurrentUser(String token) {
        if (token == null || token.isEmpty()) {
            throw new RuntimeException("未提供认证令牌");
        }
        
        // 移除 "Bearer " 前缀
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        
        String username = jwtUtil.getUsernameFromToken(token);
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
    }

    /**
     * 检查教师是否有权限操作该班级
     */
    private void checkTeacherPermission(User currentUser, SchoolClass schoolClass) {
        // 管理员有所有权限
        if (currentUser.getRole() == User.UserRole.ADMIN) {
            return;
        }
        
        // 教师只能操作自己的班级
        if (currentUser.getRole() == User.UserRole.TEACHER) {
            if (schoolClass.getTeacher() == null || 
                !schoolClass.getTeacher().getId().equals(currentUser.getId())) {
                throw new RuntimeException("您没有权限操作此班级");
            }
        } else {
            throw new RuntimeException("学生无权操作班级");
        }
    }

    /**
     * 创建班级
     */
    @Transactional
    public SchoolClass create(SchoolClass classEntity, String token) {
        User currentUser = getCurrentUser(token);
        
        // 只有教师和管理员可以创建班级
        if (currentUser.getRole() == User.UserRole.STUDENT) {
            throw new RuntimeException("学生无权创建班级");
        }
        
        // 验证班级名称不能为空
        if (classEntity.getName() == null || classEntity.getName().trim().isEmpty()) {
            throw new RuntimeException("班级名称不能为空");
        }
        
        // 自动设置当前教师为班主任(如果是教师创建)
        if (currentUser.getRole() == User.UserRole.TEACHER) {
            // 重新从数据库加载完整的User对象以确保正确关联
            User teacher = userRepository.findById(currentUser.getId())
                    .orElseThrow(() -> new RuntimeException("当前用户不存在"));
            classEntity.setTeacher(teacher);
        } else if (currentUser.getRole() == User.UserRole.ADMIN) {
            // 管理员创建班级时,如果指定了班主任则使用指定的,否则不设置
            if (classEntity.getTeacher() != null && classEntity.getTeacher().getId() != null) {
                User teacher = userRepository.findById(classEntity.getTeacher().getId())
                        .orElseThrow(() -> new RuntimeException("教师不存在"));
                if (teacher.getRole() != User.UserRole.TEACHER) {
                    throw new RuntimeException("只能指定教师作为班主任");
                }
                classEntity.setTeacher(teacher);
            }
        }
        
        SchoolClass savedClass = classRepository.save(classEntity);
        
        // 确保返回时teacher已加载
        if (savedClass.getTeacher() != null) {
            savedClass.getTeacher().getRealName(); // 触发加载
        }
        
        return savedClass;
    }

    /**
     * 更新班级
     */
    @Transactional
    public SchoolClass update(Long id, SchoolClass classEntity, String token) {
        User currentUser = getCurrentUser(token);
        
        SchoolClass existing = classRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("班级不存在"));
        
        // 检查权限
        checkTeacherPermission(currentUser, existing);
        
        // 更新基本信息
        if (classEntity.getName() != null && !classEntity.getName().trim().isEmpty()) {
            existing.setName(classEntity.getName().trim());
        }
        if (classEntity.getGrade() != null) {
            existing.setGrade(classEntity.getGrade());
        }
        if (classEntity.getMajor() != null) {
            existing.setMajor(classEntity.getMajor());
        }
        
        // 班主任不允许修改,创建后即固定
        
        return classRepository.save(existing);
    }

    /**
     * 获取删除班级前的影响信息
     */
    public Map<String, Object> getDeleteInfo(Long id, String token) {
        User currentUser = getCurrentUser(token);
        
        SchoolClass schoolClass = classRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("班级不存在"));
        
        // 检查权限
        checkTeacherPermission(currentUser, schoolClass);
        
        // 强制加载关联数据
        schoolClass.getStudents().size();
        schoolClass.getCourses().size();
        
        Map<String, Object> info = new HashMap<>();
        info.put("className", schoolClass.getName());
        info.put("studentCount", schoolClass.getStudents().size());
        info.put("courseCount", schoolClass.getCourses().size());
        info.put("canDelete", schoolClass.getStudents().isEmpty() && schoolClass.getCourses().isEmpty());
        
        return info;
    }

    /**
     * 删除班级
     */
    @Transactional
    public void delete(Long id, boolean force, String token) {
        User currentUser = getCurrentUser(token);
        
        SchoolClass schoolClass = classRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("班级不存在"));
        
        // 检查权限
        checkTeacherPermission(currentUser, schoolClass);
        
        // 强制加载关联数据
        schoolClass.getStudents().size();
        schoolClass.getCourses().size();
        
        if (force) {
            // 强制删除：先解除所有关联关系
            
            // 1. 解除班级与学生的关系
            schoolClass.getStudents().clear();
            
            // 2. 解除班级与课程的关系
            schoolClass.getCourses().clear();
            
            // 3. 保存以更新关联表
            classRepository.save(schoolClass);
            
            // 4. 删除班级
            classRepository.deleteById(id);
        } else {
            // 非强制删除：检查是否有学生或课程
            if (!schoolClass.getStudents().isEmpty()) {
                throw new RuntimeException("班级中还有 " + schoolClass.getStudents().size() + " 名学生，无法删除");
            }
            
            if (!schoolClass.getCourses().isEmpty()) {
                throw new RuntimeException("班级已关联 " + schoolClass.getCourses().size() + " 门课程，无法删除");
            }
            
            classRepository.deleteById(id);
        }
    }

    /**
     * 将学生加入班级
     */
    @Transactional
    public void addStudent(Long classId, Long studentId) {

        // 1️⃣ 班级是否存在
        SchoolClass schoolClass = classRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("班级不存在"));

        // 2️⃣ 学生是否存在
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("学生不存在"));

        // 3️⃣ 必须是学生角色
        if (student.getRole() != User.UserRole.STUDENT) {
            throw new RuntimeException("只有学生才能加入班级");
        }

        // 4️⃣ 是否已经被分配过班级（数据库级判断，关键）
        if (classRepository.existsByStudents_Id(studentId)) {
            throw new RuntimeException("该学生已分配班级");
        }

        // 5️⃣ 加入班级
        schoolClass.getStudents().add(student);

        // 6️⃣ 保存（JPA 自动维护 class_students）
        classRepository.save(schoolClass);
    }

    /**
     * 通过学号添加学生到班级
     */
    @Transactional
    public void addStudentByStudentId(Long classId, String studentId) {
        // 1️⃣ 班级是否存在
        SchoolClass schoolClass = classRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("班级不存在"));

        // 2️⃣ 通过学号查找学生
        User student = userRepository.findByStudentId(studentId)
                .orElseThrow(() -> new RuntimeException("学号不存在: " + studentId));

        // 3️⃣ 必须是学生角色
        if (student.getRole() != User.UserRole.STUDENT) {
            throw new RuntimeException("该账号不是学生");
        }

        // 4️⃣ 是否已经被分配过班级
        if (classRepository.existsByStudents_Id(student.getId())) {
            throw new RuntimeException("该学生已分配班级");
        }

        // 5️⃣ 加入班级
        schoolClass.getStudents().add(student);

        // 6️⃣ 保存
        classRepository.save(schoolClass);
    }

    /**
     * 批量添加学生到班级
     */
    @Transactional
    public void batchAddStudents(Long classId, List<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            throw new RuntimeException("学生ID列表不能为空");
        }

        // 1️⃣ 班级是否存在
        SchoolClass schoolClass = classRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("班级不存在"));

        int successCount = 0;
        int failCount = 0;
        StringBuilder errorMessages = new StringBuilder();

        for (Long studentId : studentIds) {
            try {
                // 验证学生是否存在
                User student = userRepository.findById(studentId)
                        .orElseThrow(() -> new RuntimeException("学生不存在: " + studentId));

                // 必须是学生角色
                if (student.getRole() != User.UserRole.STUDENT) {
                    throw new RuntimeException("账号不是学生: " + student.getUsername());
                }

                // 检查是否已经在当前班级（先检查，避免重复添加）
                if (schoolClass.getStudents().stream().anyMatch(s -> s.getId().equals(studentId))) {
                    throw new RuntimeException("学生已在班级中: " + (student.getRealName() != null ? student.getRealName() : student.getUsername()));
                }

                // 检查是否已经被分配过其他班级
                SchoolClass existingClass = classRepository.findByStudents_Id(studentId);
                if (existingClass != null && !existingClass.getId().equals(classId)) {
                    throw new RuntimeException("学生已分配其他班级: " + (student.getRealName() != null ? student.getRealName() : student.getUsername()));
                }

                // 加入班级
                schoolClass.getStudents().add(student);
                successCount++;
            } catch (Exception e) {
                failCount++;
                if (errorMessages.length() > 0) {
                    errorMessages.append("; ");
                }
                errorMessages.append(e.getMessage());
            }
        }

        // 保存（即使有失败，也保存成功的部分）
        if (successCount > 0) {
            classRepository.save(schoolClass);
        }

        // 如果有失败，返回详细信息
        if (failCount > 0) {
            String message = String.format("成功添加 %d 个学生，失败 %d 个。失败原因: %s", 
                    successCount, failCount, errorMessages.toString());
            // 如果全部失败，抛出异常
            if (successCount == 0) {
                throw new RuntimeException(message);
            } else {
                // 部分成功，也抛出异常但包含成功信息（前端会处理为warning）
                throw new RuntimeException(message);
            }
        }
    }

    /**
     * 将学生从班级移除
     */
    @Transactional
    public void removeStudent(Long classId, Long studentId) {

        SchoolClass schoolClass = classRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("班级不存在"));

        schoolClass.getStudents()
                .removeIf(u -> u.getId().equals(studentId));

        classRepository.save(schoolClass);
    }
}
