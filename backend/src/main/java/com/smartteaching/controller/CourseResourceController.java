package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.entity.Course;
import com.smartteaching.entity.CourseResource;
import com.smartteaching.entity.User;
import com.smartteaching.repository.CourseRepository;
import com.smartteaching.repository.CourseResourceRepository;
import com.smartteaching.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/course-resources")
public class CourseResourceController {
    
    @Autowired
    private CourseResourceRepository resourceRepository;
    
    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private UserService userService;
    
    @Value("${file.upload-dir}")
    private String uploadDir;
    
    /**
     * 初始化方法：确保上传目录存在
     */
    @jakarta.annotation.PostConstruct
    public void init() {
        try {
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
                System.out.println("创建上传目录: " + uploadPath.toAbsolutePath());
            } else {
                System.out.println("上传目录已存在: " + uploadPath.toAbsolutePath());
            }
        } catch (IOException e) {
            System.err.println("无法创建上传目录: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 获取课程的所有资源
     */
    @GetMapping
    public ApiResponse<List<CourseResource>> getResources(
            @RequestParam Long courseId,
            @RequestParam(required = false) String resourceType,
            HttpServletRequest request) {
        try {
            List<CourseResource> resources;
            if (resourceType != null && !resourceType.isEmpty()) {
                resources = resourceRepository.findByCourseIdAndResourceType(
                    courseId, 
                    CourseResource.ResourceType.valueOf(resourceType)
                );
            } else {
                resources = resourceRepository.findByCourseIdOrderByUploadTimeDesc(courseId);
            }
            return ApiResponse.success(resources);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取资源列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传课程资源（仅教师）
     */
    @PostMapping("/upload")
    public ApiResponse<CourseResource> uploadResource(
            @RequestParam("file") MultipartFile file,
            @RequestParam("courseId") Long courseId,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "resourceType", required = false) String resourceType,
            HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以上传课程资源");
            }
            
            Course course = courseRepository.findById(courseId).orElse(null);
            if (course == null) {
                return ApiResponse.error("课程不存在");
            }
            
            // 验证课程是否属于上传者（教师需要是课程的授课教师）
            if (course.getTeacher() != null && !course.getTeacher().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只能为自己教授的课程上传资源");
            }
            
            if (file.isEmpty()) {
                return ApiResponse.error("文件不能为空");
            }
            
            // 检查文件大小限制（100MB）
            long maxSize = 100 * 1024 * 1024; // 100MB
            if (file.getSize() > maxSize) {
                return ApiResponse.error("文件大小不能超过100MB");
            }
            
            // 检查是否已存在同名文件
            String originalFilename = file.getOriginalFilename();
            List<CourseResource> existingResources = resourceRepository.findByCourseIdOrderByUploadTimeDesc(courseId);
            boolean duplicateExists = existingResources.stream()
                .anyMatch(r -> r.getFileName().equals(originalFilename) && 
                              r.getUploader().getId().equals(currentUser.getId()));
            
            if (duplicateExists) {
                return ApiResponse.error("您已上传过同名文件：" + originalFilename + "，请先删除旧文件或重命名后再上传");
            }
            
            // 创建上传目录
            String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            Path uploadPath = Paths.get(uploadDir, "course-resources", datePath);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // 生成唯一文件名
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String uniqueFilename = UUID.randomUUID().toString() + fileExtension;
            
            // 保存文件
            Path filePath = uploadPath.resolve(uniqueFilename);
            file.transferTo(filePath.toFile());
            
            // 构建访问URL
            String fileUrl = "/course-resources/" + datePath + "/" + uniqueFilename;
            
            // 自动判断资源类型
            CourseResource.ResourceType type = determineResourceType(fileExtension, resourceType);
            
            // 保存资源信息到数据库
            CourseResource resource = new CourseResource();
            resource.setCourse(course);
            resource.setFileName(originalFilename);
            resource.setFileUrl(fileUrl);
            resource.setFileSize(file.getSize());
            resource.setFileType(fileExtension.replace(".", ""));
            resource.setDescription(description);
            resource.setResourceType(type);
            resource.setUploader(currentUser);
            resource.setDownloadCount(0);
            
            CourseResource saved = resourceRepository.save(resource);
            return ApiResponse.success(saved);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("上传失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除课程资源（仅上传者）
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteResource(@PathVariable Long id, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以删除课程资源");
            }
            
            CourseResource resource = resourceRepository.findById(id).orElse(null);
            if (resource == null) {
                return ApiResponse.error("资源不存在");
            }
            
            // 检查是否是上传者
            if (!resource.getUploader().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只能删除自己上传的资源");
            }
            
            // 删除文件
            try {
                String fileUrl = resource.getFileUrl();
                if (fileUrl.startsWith("/course-resources/")) {
                    Path filePath = Paths.get(uploadDir, fileUrl.replace("/course-resources/", ""));
                    Files.deleteIfExists(filePath);
                }
            } catch (IOException e) {
                // 文件删除失败不影响数据库记录删除
                e.printStackTrace();
            }
            
            // 删除数据库记录
            resourceRepository.deleteById(id);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("删除失败: " + e.getMessage());
        }
    }
    
    /**
     * 下载资源
     */
    @GetMapping("/download/{id}")
    public ResponseEntity<Resource> downloadResource(@PathVariable Long id) {
        try {
            System.out.println("开始下载资源 ID: " + id);
            
            CourseResource resource = resourceRepository.findById(id).orElse(null);
            if (resource == null) {
                System.err.println("资源不存在: " + id);
                return ResponseEntity.notFound().build();
            }
            
            System.out.println("资源信息: " + resource.getFileName() + ", URL: " + resource.getFileUrl());
            
            // 增加下载次数
            resource.setDownloadCount(resource.getDownloadCount() + 1);
            resourceRepository.save(resource);
            
            // 获取文件
            String fileUrl = resource.getFileUrl();
            String relativePath = fileUrl.replace("/course-resources/", "");
            Path filePath = Paths.get(uploadDir, "course-resources", relativePath);
            
            System.out.println("文件完整路径: " + filePath.toAbsolutePath());
            System.out.println("文件是否存在: " + Files.exists(filePath));
            
            Resource fileResource = new UrlResource(filePath.toUri());
            
            if (!fileResource.exists()) {
                System.err.println("文件不存在: " + filePath);
                return ResponseEntity.notFound().build();
            }
            
            // 设置响应头
            String encodedFilename = URLEncoder.encode(resource.getFileName(), StandardCharsets.UTF_8)
                    .replace("+", "%20");
            
            System.out.println("下载成功: " + resource.getFileName());
            
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename=\"" + encodedFilename + "\"; filename*=UTF-8''" + encodedFilename)
                    .body(fileResource);
        } catch (Exception e) {
            System.err.println("下载失败: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * 更新资源描述
     */
    @PutMapping("/{id}")
    public ApiResponse<CourseResource> updateResource(
            @PathVariable Long id,
            @RequestBody Map<String, String> updates,
            HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以更新课程资源");
            }
            
            CourseResource resource = resourceRepository.findById(id).orElse(null);
            if (resource == null) {
                return ApiResponse.error("资源不存在");
            }
            
            // 检查是否是上传者
            if (!resource.getUploader().getId().equals(currentUser.getId())) {
                return ApiResponse.error("只能更新自己上传的资源");
            }
            
            // 更新描述
            if (updates.containsKey("description")) {
                resource.setDescription(updates.get("description"));
            }
            
            CourseResource updated = resourceRepository.save(resource);
            return ApiResponse.success(updated);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("更新失败: " + e.getMessage());
        }
    }
    
    /**
     * 根据文件扩展名判断资源类型
     */
    private CourseResource.ResourceType determineResourceType(String extension, String providedType) {
        if (providedType != null && !providedType.isEmpty()) {
            try {
                return CourseResource.ResourceType.valueOf(providedType.toUpperCase());
            } catch (IllegalArgumentException e) {
                // 忽略，使用自动判断
            }
        }
        
        String ext = extension.toLowerCase();
        if (ext.matches("\\.(pdf|doc|docx|ppt|pptx|xls|xlsx|txt)")) {
            return CourseResource.ResourceType.DOCUMENT;
        } else if (ext.matches("\\.(mp4|avi|mov|wmv|flv|mkv)")) {
            return CourseResource.ResourceType.VIDEO;
        } else if (ext.matches("\\.(mp3|wav|flac|aac)")) {
            return CourseResource.ResourceType.AUDIO;
        } else if (ext.matches("\\.(jpg|jpeg|png|gif|bmp|svg)")) {
            return CourseResource.ResourceType.IMAGE;
        } else if (ext.matches("\\.(java|py|cpp|c|js|html|css|sql|sh)")) {
            return CourseResource.ResourceType.CODE;
        } else {
            return CourseResource.ResourceType.OTHER;
        }
    }
}
