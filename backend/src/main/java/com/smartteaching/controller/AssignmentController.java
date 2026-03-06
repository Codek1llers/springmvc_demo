package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.entity.Assignment;
import com.smartteaching.entity.AssignmentGradingAuth;
import com.smartteaching.entity.AssignmentSubmission;
import com.smartteaching.entity.User;
import com.smartteaching.repository.AssignmentGradingAuthRepository;
import com.smartteaching.repository.AssignmentRepository;
import com.smartteaching.repository.AssignmentSubmissionRepository;
import com.smartteaching.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/assignments")
public class AssignmentController {
    @Autowired
    private AssignmentRepository assignmentRepository;
    @Autowired
    private AssignmentSubmissionRepository submissionRepository;
    @Autowired
    private AssignmentGradingAuthRepository gradingAuthRepository;
    @Autowired
    private UserService userService;
    @Autowired(required = false)
    private MinioClient minioClient;
    
    @Value("${minio.bucket-name:teaching-platform}")
    private String bucketName;
    
    @Value("${minio.endpoint:http://localhost:9000}")
    private String minioEndpoint;
    
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    public ApiResponse<List<Assignment>> list(@RequestParam(required = false) Long courseId,
                                              @RequestParam(required = false) Long classId,
                                              @RequestParam(required = false) String status,
                                              HttpServletRequest request) {
        try {
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
        List<Assignment> assignments;
            
            // 如果是教师，显示自己发布的作业 + 被授权的作业
            if (currentUser != null && currentUser.getRole() == User.UserRole.TEACHER) {
                // 1. 查询自己发布的作业
                List<Assignment> myAssignments;
                if (courseId != null && classId != null) {
                    myAssignments = assignmentRepository.findByCourseIdAndClassIdAndTeacherId(courseId, classId, currentUser.getId());
                } else if (courseId != null) {
                    myAssignments = assignmentRepository.findByCourseIdAndTeacherId(courseId, currentUser.getId());
                } else if (classId != null) {
                    myAssignments = assignmentRepository.findByClassEntityIdAndTeacherId(classId, currentUser.getId());
                } else {
                    myAssignments = assignmentRepository.findByTeacherId(currentUser.getId());
                }
                
                // 2. 查询被授权的作业
                List<AssignmentGradingAuth> auths = gradingAuthRepository.findByTeacherId(currentUser.getId());
                List<Assignment> authorizedAssignments = auths.stream()
                    .map(auth -> {
                        Assignment a = auth.getAssignment();
                        if (a != null) {
                            // 触发懒加载
                            if (a.getTeacher() != null) a.getTeacher().getId();
                            if (a.getCourse() != null) a.getCourse().getId();
                            if (a.getClassEntity() != null) a.getClassEntity().getId();
                        }
                        return a;
                    })
                    .filter(a -> a != null)
                    .collect(Collectors.toList());
                
                // 3. 合并两个列表（去重）
                assignments = myAssignments;
                for (Assignment auth : authorizedAssignments) {
                    if (!assignments.stream().anyMatch(a -> a.getId().equals(auth.getId()))) {
                        assignments.add(auth);
                    }
                }
            } else {
                // 学生或管理员可以看到所有作业（或根据课程/班级过滤）
        if (courseId != null && classId != null) {
            assignments = assignmentRepository.findByCourseIdAndClassId(courseId, classId);
        } else if (courseId != null) {
            assignments = assignmentRepository.findByCourseId(courseId);
        } else if (classId != null) {
            assignments = assignmentRepository.findByClassEntityId(classId);
        } else {
            assignments = assignmentRepository.findAll();
                }
        }

        // 根据状态筛选
            if (status != null && assignments != null) {
            LocalDateTime now = LocalDateTime.now();
            assignments = assignments.stream().filter(a -> {
                    if (a == null) return false;
                if ("NOT_STARTED".equals(status)) {
                        return a.getCreateTime() != null && a.getCreateTime().isAfter(now);
                } else if ("IN_PROGRESS".equals(status)) {
                        return a.getCreateTime() != null && a.getCreateTime().isBefore(now) && a.getDeadline() != null && a.getDeadline().isAfter(now);
                } else if ("ENDED".equals(status)) {
                        return a.getDeadline() != null && a.getDeadline().isBefore(now);
                }
                return true;
            }).collect(Collectors.toList());
        }
        
            // 触发懒加载以避免序列化错误
            if (assignments != null) {
                for (Assignment a : assignments) {
                    if (a.getCourse() != null) {
                        a.getCourse().getId();
                        a.getCourse().getName();
                    }
                    if (a.getClassEntity() != null) {
                        a.getClassEntity().getId();
                        a.getClassEntity().getName();
                    }
                    if (a.getTeacher() != null) {
                        a.getTeacher().getId();
                        a.getTeacher().getRealName();
                    }
                }
            }

            return ApiResponse.success(assignments != null ? assignments : List.of());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("加载作业列表失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<Assignment> getById(@PathVariable Long id, HttpServletRequest request) {
        try {
            Assignment assignment = assignmentRepository.findById(id).orElse(null);
            if (assignment == null) {
                return ApiResponse.error("作业不存在");
            }
            
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            // 如果是教师，检查权限
            if (currentUser != null && currentUser.getRole() == User.UserRole.TEACHER) {
                boolean hasPermission = false;
                
                // 检查是否是作业创建者
                if (assignment.getTeacher() != null && assignment.getTeacher().getId().equals(currentUser.getId())) {
                    hasPermission = true;
                } else {
                    // 检查是否有授权
                    if (gradingAuthRepository.findByAssignmentIdAndTeacherId(id, currentUser.getId()).isPresent()) {
                        hasPermission = true;
                    }
                }
                
                if (!hasPermission) {
                    return ApiResponse.error("您没有权限查看此作业");
                }
            }
            
            // 触发懒加载以避免序列化错误
            if (assignment.getTeacher() != null) {
                assignment.getTeacher().getId();
                assignment.getTeacher().getRealName();
            }
            if (assignment.getCourse() != null) {
                assignment.getCourse().getId();
                assignment.getCourse().getName();
            }
            if (assignment.getClassEntity() != null) {
                assignment.getClassEntity().getId();
                assignment.getClassEntity().getName();
            }
            
            return ApiResponse.success(assignment);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("加载作业详情失败: " + e.getMessage());
        }
    }

    @PostMapping
    public ApiResponse<Assignment> create(@RequestBody Assignment assignment, HttpServletRequest request) {
        try {
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以创建作业");
            }
            
            assignment.setTeacher(currentUser);
            Assignment saved = assignmentRepository.save(assignment);
            
            // 触发懒加载以避免序列化错误
            if (saved.getTeacher() != null) {
                saved.getTeacher().getId();
                saved.getTeacher().getRealName();
            }
            if (saved.getCourse() != null) {
                saved.getCourse().getId();
                saved.getCourse().getName();
            }
            if (saved.getClassEntity() != null) {
                saved.getClassEntity().getId();
                saved.getClassEntity().getName();
            }
            
            return ApiResponse.success(saved);
        } catch (Exception e) {
            return ApiResponse.error("创建失败: " + e.getMessage());
        }
    }
    
    /**
     * 更新作业
     */
    @PutMapping("/{id}")
    public ApiResponse<Assignment> update(@PathVariable Long id, @RequestBody Assignment assignment, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以编辑作业");
            }
            
            Assignment existing = assignmentRepository.findById(id).orElse(null);
            if (existing == null) {
                return ApiResponse.error("作业不存在");
            }
            
            // 检查是否是作业创建者
            if (existing.getTeacher() != null && !existing.getTeacher().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只能编辑自己创建的作业");
            }
            
            // 更新字段
            existing.setTitle(assignment.getTitle());
            existing.setDescription(assignment.getDescription());
            existing.setDeadline(assignment.getDeadline());
            existing.setCourse(assignment.getCourse());
            existing.setClassEntity(assignment.getClassEntity());
            
            Assignment saved = assignmentRepository.save(existing);
            
            // 触发懒加载以避免序列化错误
            if (saved.getTeacher() != null) {
                saved.getTeacher().getId();
                saved.getTeacher().getRealName();
            }
            if (saved.getCourse() != null) {
                saved.getCourse().getId();
                saved.getCourse().getName();
            }
            if (saved.getClassEntity() != null) {
                saved.getClassEntity().getId();
                saved.getClassEntity().getName();
            }
            
            return ApiResponse.success(saved);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("更新失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除作业（有限制）
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以删除作业");
            }
            
            Assignment assignment = assignmentRepository.findById(id).orElse(null);
            if (assignment == null) {
                return ApiResponse.error("作业不存在");
            }
            
            // 检查是否是作业创建者
            if (assignment.getTeacher() != null && !assignment.getTeacher().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只能删除自己创建的作业");
            }
            
            // 检查是否有提交记录
            List<AssignmentSubmission> submissions = submissionRepository.findByAssignmentId(id);
            if (submissions != null && !submissions.isEmpty()) {
                // 检查是否有已批改的提交
                boolean hasGradedSubmissions = submissions.stream()
                    .anyMatch(s -> s.getStatus() == AssignmentSubmission.SubmissionStatus.GRADED);
                
                if (hasGradedSubmissions) {
                    return ApiResponse.error("该作业已有批改记录，不能删除。如需撤销请先退回所有已批改的提交。");
                }
                
                // 有提交但未批改，给出警告性提示
                return ApiResponse.error(String.format("该作业已有%d个学生提交，建议不要删除。如确需删除，请先清理提交记录。", submissions.size()));
            }
            
            assignmentRepository.deleteById(id);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("删除失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/submissions")
    public ApiResponse<List<AssignmentSubmission>> getSubmissions(@PathVariable Long id, HttpServletRequest request) {
        try {
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            // 验证作业是否存在
            Assignment assignment = assignmentRepository.findById(id).orElse(null);
            if (assignment == null) {
                return ApiResponse.error("作业不存在");
            }
            
            // 如果是教师，检查权限
            if (currentUser != null && currentUser.getRole() == User.UserRole.TEACHER) {
                boolean hasPermission = false;
                
                // 检查是否是作业创建者
                if (assignment.getTeacher() != null && assignment.getTeacher().getId().equals(currentUser.getId())) {
                    hasPermission = true;
                } else {
                    // 检查是否有授权
                    if (gradingAuthRepository.findByAssignmentIdAndTeacherId(id, currentUser.getId()).isPresent()) {
                        hasPermission = true;
                    }
                }
                
                if (!hasPermission) {
                    return ApiResponse.error("您没有权限查看此作业的提交");
                }
            }
            
        return ApiResponse.success(submissionRepository.findByAssignmentId(id));
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("加载提交列表失败: " + e.getMessage());
        }
    }

    @PostMapping("/{id}/submit")
    public ApiResponse<AssignmentSubmission> submit(
            @PathVariable Long id,
            @RequestBody AssignmentSubmission submission,
            HttpServletRequest request) {
        try {
            System.out.println("收到作业提交请求，作业ID: " + id);
            System.out.println("提交内容: " + submission.getContent());
            System.out.println("附件数据: " + submission.getAttachments());
            
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.STUDENT) {
                return ApiResponse.error("只有学生可以提交作业");
            }
            
            System.out.println("当前用户: " + currentUser.getUsername() + " (ID: " + currentUser.getId() + ")");
            
            // 验证作业是否存在
            Assignment assignment = assignmentRepository.findById(id).orElse(null);
            if (assignment == null) {
                return ApiResponse.error("作业不存在");
            }
            
            // 检查是否已截止
            if (assignment.getDeadline() != null && assignment.getDeadline().isBefore(LocalDateTime.now())) {
                return ApiResponse.error("作业已截止，无法提交");
            }
            
            // 检查是否已提交过（可能有重复记录，取最新的）
            List<AssignmentSubmission> existingList = submissionRepository
                    .findByAssignmentIdAndStudentId(id, currentUser.getId());
            AssignmentSubmission existing = null;
            if (existingList != null && !existingList.isEmpty()) {
                // 如果有多个，取最新的（按提交时间降序）
                existing = existingList.stream()
                    .max((a, b) -> {
                        if (a.getSubmitTime() == null && b.getSubmitTime() == null) return 0;
                        if (a.getSubmitTime() == null) return -1;
                        if (b.getSubmitTime() == null) return 1;
                        return a.getSubmitTime().compareTo(b.getSubmitTime());
                    })
                    .orElse(existingList.get(0));
                    
                System.out.println("找到已有提交记录，ID: " + existing.getId() + ", 状态: " + existing.getStatus());
                
                // 已批改的作业不能修改（除非被退回）
                if (existing.getStatus() == AssignmentSubmission.SubmissionStatus.GRADED) {
                    return ApiResponse.error("作业已批改，无法修改。如需修改请联系老师退回。");
                }
            } else {
                System.out.println("未找到已有提交记录，创建新记录");
            }
            
            // 处理附件
            if (submission.getAttachments() != null) {
                System.out.println("附件长度: " + submission.getAttachments().length());
            }
            
            if (existing != null) {
                // 更新现有提交（可能是重新提交被退回的作业）
                existing.setContent(submission.getContent());
                existing.setAttachments(submission.getAttachments());
                existing.setSubmitTime(LocalDateTime.now());
                existing.setStatus(AssignmentSubmission.SubmissionStatus.SUBMITTED);
                // 重新提交时清空之前的评分和退回原因
                existing.setScore(null);
                // 保留评语，但移除退回原因标记
                if (existing.getComment() != null && existing.getComment().contains("【退回原因】")) {
                    String comment = existing.getComment();
                    int index = comment.indexOf("【退回原因】");
                    if (index > 0) {
                        existing.setComment(comment.substring(0, index).trim());
                    } else {
                        existing.setComment(null);
                    }
                } else {
                    existing.setComment(null);
                }
                
                System.out.println("更新提交记录，附件: " + existing.getAttachments());
                AssignmentSubmission saved = submissionRepository.save(existing);
                System.out.println("保存成功，返回ID: " + saved.getId());
                return ApiResponse.success(saved);
            } else {
                // 创建新提交
                AssignmentSubmission newSubmission = new AssignmentSubmission();
                newSubmission.setAssignment(assignment);
                newSubmission.setStudent(currentUser);
                newSubmission.setContent(submission.getContent());
                newSubmission.setAttachments(submission.getAttachments());
                newSubmission.setSubmitTime(LocalDateTime.now());
                newSubmission.setStatus(AssignmentSubmission.SubmissionStatus.SUBMITTED);
                
                System.out.println("创建新提交记录，附件: " + newSubmission.getAttachments());
                AssignmentSubmission saved = submissionRepository.save(newSubmission);
                System.out.println("保存成功，返回ID: " + saved.getId());
                return ApiResponse.success(saved);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("提交失败，错误: " + e.getMessage());
            return ApiResponse.error("提交失败: " + e.getMessage());
        }
    }

    @PutMapping("/submissions/{submissionId}/grade")
    public ApiResponse<AssignmentSubmission> grade(
            @PathVariable Long submissionId,
            @RequestBody AssignmentSubmission submission,
            HttpServletRequest request) {
        try {
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以批改作业");
            }
            
            AssignmentSubmission existing = submissionRepository.findById(submissionId).orElse(null);
            if (existing == null) {
                return ApiResponse.error("提交记录不存在");
            }
            
            // 检查批改权限
            Assignment assignment = existing.getAssignment();
            boolean hasPermission = false;
            
            // 检查是否是作业创建者
            if (assignment.getTeacher() != null && assignment.getTeacher().getId().equals(currentUser.getId())) {
                hasPermission = true;
            } else {
                // 检查是否有授权
                if (gradingAuthRepository.findByAssignmentIdAndTeacherId(
                        assignment.getId(), currentUser.getId()).isPresent()) {
                    hasPermission = true;
                }
            }
            
            if (!hasPermission) {
                return ApiResponse.error("您没有权限批改此作业，请联系作业创建者授权");
            }
            
            existing.setScore(submission.getScore());
            existing.setComment(submission.getComment());
            existing.setStatus(AssignmentSubmission.SubmissionStatus.GRADED);
            return ApiResponse.success(submissionRepository.save(existing));
        } catch (Exception e) {
            return ApiResponse.error("批改失败: " + e.getMessage());
        }
    }
    
    /**
     * 退回提交（老师打回，学生可以重新提交）
     */
    @PutMapping("/submissions/{submissionId}/reject")
    public ApiResponse<AssignmentSubmission> reject(
            @PathVariable Long submissionId,
            @RequestParam(required = false) String reason,
            HttpServletRequest request) {
        try {
            System.out.println("开始退回作业，submissionId: " + submissionId + ", reason: " + reason);
            
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以退回作业");
            }
            
            AssignmentSubmission existing = submissionRepository.findById(submissionId).orElse(null);
            if (existing == null) {
                return ApiResponse.error("提交记录不存在");
            }
            
            System.out.println("当前提交状态: " + existing.getStatus());
            
            // 检查权限
            Assignment assignment = existing.getAssignment();
            boolean hasPermission = false;
            
            // 检查是否是作业创建者
            if (assignment.getTeacher() != null && assignment.getTeacher().getId().equals(currentUser.getId())) {
                hasPermission = true;
            } else {
                // 检查是否有授权
                if (gradingAuthRepository.findByAssignmentIdAndTeacherId(
                        assignment.getId(), currentUser.getId()).isPresent()) {
                    hasPermission = true;
                }
            }
            
            if (!hasPermission) {
                return ApiResponse.error("您没有权限退回此作业");
            }
            
            // 设置为退回状态
            System.out.println("设置状态为REJECTED");
            existing.setStatus(AssignmentSubmission.SubmissionStatus.REJECTED);
            
            // 如果有退回原因，添加到评语中
            if (reason != null && !reason.trim().isEmpty()) {
                String currentComment = existing.getComment() != null ? existing.getComment() : "";
                existing.setComment(currentComment + (currentComment.isEmpty() ? "" : "\n") + "【退回原因】" + reason);
            }
            
            // 清空分数
            existing.setScore(null);
            
            System.out.println("准备保存提交记录，状态: " + existing.getStatus());
            AssignmentSubmission saved = submissionRepository.save(existing);
            System.out.println("保存成功，返回状态: " + saved.getStatus());
            
            return ApiResponse.success(saved);
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("退回失败，错误：" + e.getMessage());
            return ApiResponse.error("退回失败: " + e.getMessage());
        }
    }
    
    /**
     * 文件上传接口
     */
    @PostMapping("/upload")
    public ApiResponse<String> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ApiResponse.error("文件为空");
            }
            
            String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
            String objectName = "assignments/" + fileName;
            
            System.out.println("收到文件上传请求: " + file.getOriginalFilename() + ", 大小: " + file.getSize() + " bytes");
            
            // 使用本地文件系统存储
            String uploadDir = "uploads/assignments";
            Path uploadPath = Paths.get(uploadDir);
            
            // 确保目录存在
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
                System.out.println("创建目录: " + uploadPath.toAbsolutePath());
            }
            
            // 保存文件
            Path filePath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            System.out.println("文件已保存到: " + filePath.toAbsolutePath() + ", 大小: " + Files.size(filePath) + " bytes");
            
            // 返回文件标识
            return ApiResponse.success("file:" + objectName);
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("文件上传失败: " + e.getMessage());
            return ApiResponse.error("文件上传失败: " + e.getMessage());
        }
    }
    
    /**
     * 文件下载接口
     */
    @GetMapping("/files/{filename:.+}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String filename, HttpServletRequest request) {
        try {
            System.out.println("文件下载请求: " + filename);
            
            String uploadDir = "uploads/assignments";
            Path filePath = Paths.get(uploadDir).resolve(filename).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            
            if (!resource.exists() || !resource.isReadable()) {
                System.err.println("文件不存在或不可读: " + filePath.toAbsolutePath());
                return ResponseEntity.notFound().build();
            }
            
            // 提取原始文件名（UUID_之后的部分）
            String originalFilename = filename.substring(filename.indexOf("_") + 1);
            String encodedFilename = URLEncoder.encode(originalFilename, StandardCharsets.UTF_8).replace("+", "%20");
            
            // 设置Content-Type
            String contentType = request.getServletContext().getMimeType(resource.getFile().getAbsolutePath());
            if (contentType == null) {
                contentType = "application/octet-stream";
            }
            
            System.out.println("返回文件: " + originalFilename + ", Content-Type: " + contentType);
            
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename)
                    .body(resource);
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("文件下载失败: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * 授权其他老师批改作业
     */
    @PostMapping("/{id}/authorize-grading")
    public ApiResponse<AssignmentGradingAuth> authorizeGrading(
            @PathVariable Long id,
            @RequestParam Long teacherId,
            HttpServletRequest request) {
        try {
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以授权");
            }
            
            // 验证作业是否存在
            Assignment assignment = assignmentRepository.findById(id).orElse(null);
            if (assignment == null) {
                return ApiResponse.error("作业不存在");
            }
            
            // 检查是否是作业创建者
            if (assignment.getTeacher() == null || !assignment.getTeacher().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只有作业创建者可以授权");
            }
            
            // 验证被授权的老师是否存在
            User authorizedTeacher = userService.findById(teacherId);
            if (authorizedTeacher == null || authorizedTeacher.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("被授权的用户必须是教师");
            }
            
            // 检查是否已经授权过
            if (gradingAuthRepository.findByAssignmentIdAndTeacherId(id, teacherId).isPresent()) {
                return ApiResponse.error("该教师已被授权");
            }
            
            // 创建授权记录
            AssignmentGradingAuth auth = new AssignmentGradingAuth();
            auth.setAssignment(assignment);
            auth.setTeacher(authorizedTeacher);
            auth.setAuthorizedBy(currentUser);
            
            return ApiResponse.success(gradingAuthRepository.save(auth));
        } catch (Exception e) {
            return ApiResponse.error("授权失败: " + e.getMessage());
        }
    }
    
    /**
     * 取消授权
     */
    @DeleteMapping("/{id}/authorize-grading/{teacherId}")
    public ApiResponse<?> revokeGradingAuth(
            @PathVariable Long id,
            @PathVariable Long teacherId,
            HttpServletRequest request) {
        try {
            // 获取当前登录用户
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ApiResponse.error("未登录");
            }
            
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以取消授权");
            }
            
            // 验证作业是否存在
            Assignment assignment = assignmentRepository.findById(id).orElse(null);
            if (assignment == null) {
                return ApiResponse.error("作业不存在");
            }
            
            // 检查是否是作业创建者
            if (assignment.getTeacher() == null || !assignment.getTeacher().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只有作业创建者可以取消授权");
            }
            
            // 删除授权记录
            gradingAuthRepository.findByAssignmentIdAndTeacherId(id, teacherId)
                    .ifPresent(gradingAuthRepository::delete);
            
            return ApiResponse.success("取消授权成功");
        } catch (Exception e) {
            return ApiResponse.error("取消授权失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取作业的授权列表
     */
    @GetMapping("/{id}/grading-auths")
    public ApiResponse<List<AssignmentGradingAuth>> getGradingAuths(@PathVariable Long id) {
        try {
            List<AssignmentGradingAuth> auths = gradingAuthRepository.findByAssignmentId(id);
            // 触发懒加载，确保 teacher 对象被加载
            auths.forEach(auth -> {
                if (auth.getTeacher() != null) {
                    auth.getTeacher().getId();
                    auth.getTeacher().getUsername();
                    auth.getTeacher().getRealName();
                }
                if (auth.getAuthorizedBy() != null) {
                    auth.getAuthorizedBy().getId();
                }
                if (auth.getAssignment() != null) {
                    auth.getAssignment().getId();
                }
            });
            return ApiResponse.success(auths);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取授权列表失败: " + e.getMessage());
        }
    }
}




