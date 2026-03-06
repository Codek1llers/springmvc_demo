package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.dto.BatchImportResult;
import com.smartteaching.dto.ChangePasswordRequest;
import com.smartteaching.entity.User;
import com.smartteaching.repository.UserRepository;
import com.smartteaching.service.UserService;
import com.smartteaching.util.PasswordUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserService userService;

    @GetMapping
    public ApiResponse<List<User>> list(@RequestParam(required = false) String role,
                                        @RequestParam(required = false) String username,
                                        @RequestParam(required = false) Boolean unassigned,
                                        @RequestParam(required = false) Boolean locked) {
        List<User> users;
        
        // 如果查询被锁定的用户
        if (Boolean.TRUE.equals(locked)) {
            users = userService.findLockedUsers();
        }
        // 如果请求未分班学生
        else if (Boolean.TRUE.equals(unassigned) && role != null && "STUDENT".equals(role)) {
            users = userRepository.findUnassignedStudents();
        } else if (role != null && !role.isEmpty() && username != null && !username.isEmpty()) {
            // 同时按角色和用户名搜索
            users = userRepository.findByRoleAndUsernameContaining(
                    User.UserRole.valueOf(role), username);
        } else if (role != null && !role.isEmpty()) {
            // 只按角色搜索
            users = userRepository.findByRole(User.UserRole.valueOf(role));
        } else if (username != null && !username.isEmpty()) {
            // 只按用户名模糊搜索
            users = userRepository.findByUsernameContaining(username);
        } else {
            // 查询所有
            users = userRepository.findAll();
        }
        
        return ApiResponse.success(users);
    }
    
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        try {
            User user = userRepository.findById(id).orElse(null);
            if (user == null) {
                return ApiResponse.error("用户不存在");
            }
            userRepository.deleteById(id);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            return ApiResponse.error("删除失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<User> getById(@PathVariable Long id) {
        return ApiResponse.success(userRepository.findById(id).orElse(null));
    }

    @PutMapping("/{id}")
    public ApiResponse<User> update(@PathVariable Long id, @RequestBody User userRequest) {
        try {
            User existingUser = userRepository.findById(id).orElse(null);
            if (existingUser == null) {
                return ApiResponse.error("用户不存在");
            }

            // 只更新允许修改的字段
            // 用户名可修改（包含学生），需检查唯一性，且不能与旧用户名相同
            if (userRequest.getUsername() != null && !userRequest.getUsername().trim().isEmpty()) {
                String newUsername = userRequest.getUsername().trim();
                String oldUsername = existingUser.getUsername();

                // 只有在真的修改用户名时才处理
                if (!newUsername.equals(oldUsername)) {
                    // 排除当前用户自身
                    if (userRepository.existsByUsernameAndIdNot(newUsername, existingUser.getId())) {
                        return ApiResponse.error("用户名已存在");
                    }
                    existingUser.setUsername(newUsername);
                }
                // 相同则直接忽略，不报错

            }
            if (userRequest.getRealName() != null) {
                existingUser.setRealName(userRequest.getRealName());
            }
            if (userRequest.getEmail() != null) {
                existingUser.setEmail(userRequest.getEmail());
            }
            if (userRequest.getPhone() != null) {
                existingUser.setPhone(userRequest.getPhone());
            }

            User savedUser = userRepository.save(existingUser);
            return ApiResponse.success(savedUser);
        } catch (Exception e) {
            return ApiResponse.error("更新失败: " + e.getMessage());
        }
    }

    /**
     * Excel批量导入学生
     * POST /api/users/batch-import
     */
    @PostMapping("/batch-import")
    public ApiResponse<BatchImportResult> batchImport(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ApiResponse.error("文件不能为空");
            }
            
            String filename = file.getOriginalFilename();
            if (filename == null || (!filename.endsWith(".xlsx") && !filename.endsWith(".xls"))) {
                return ApiResponse.error("请上传Excel文件（.xlsx或.xls格式）");
            }
            
            BatchImportResult result = userService.batchImportStudents(file);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error("导入失败: " + e.getMessage());
        }
    }
    
    /**
     * 下载Excel导入模板
     * GET /api/users/import-template
     */
    @GetMapping("/import-template")
    public ResponseEntity<Resource> downloadTemplate() {
        try {
            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("学生信息");
            
            // 创建表头
            Row headerRow = sheet.createRow(0);
            String[] headers = {
                    "学号",
                    "姓名",
                    "用户名(可空，默认=姓名)",
                    "密码(可空，默认=学号)",
                    "邮箱(可空)",
                    "手机号(可空)"
            };
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // 创建示例数据行
            Row exampleRow = sheet.createRow(1);
            exampleRow.createCell(0).setCellValue("2021001");
            exampleRow.createCell(1).setCellValue("张三");
            exampleRow.createCell(2).setCellValue("student001");
            exampleRow.createCell(3).setCellValue("12345678");
            exampleRow.createCell(4).setCellValue("student001@example.com");
            exampleRow.createCell(5).setCellValue("13800138001");
            
            // 自动调整列宽
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            
            // 转换为字节数组
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            workbook.close();
            
            ByteArrayResource resource = new ByteArrayResource(outputStream.toByteArray());
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=student_import_template.xlsx")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(resource);
        } catch (Exception e) {
            throw new RuntimeException("生成模板失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}/password")
    public ApiResponse<?> changePassword(@PathVariable Long id, @RequestBody ChangePasswordRequest request) {
        try {
            User user = userRepository.findById(id).orElse(null);
            if (user == null) {
                return ApiResponse.error("用户不存在");
            }

            // 验证旧密码
            if (!PasswordUtil.matches(request.getOldPassword(), user.getPassword())) {
                return ApiResponse.error("旧密码错误");
            }

            // 验证新密码不能与旧密码相同
            if (PasswordUtil.matches(request.getNewPassword(), user.getPassword())) {
                return ApiResponse.error("新密码不能与旧密码相同");
            }

            // 验证新密码强度
            String newPassword = request.getNewPassword();
            if (newPassword == null || newPassword.length() < 8) {
                return ApiResponse.error("新密码长度至少8位");
            }
            if (!newPassword.matches(".*[a-zA-Z].*") || !newPassword.matches(".*\\d.*")) {
                return ApiResponse.error("新密码必须包含字母和数字");
            }

            // 更新密码
            user.setPassword(PasswordUtil.encode(newPassword));
            userRepository.save(user);

            return ApiResponse.success("密码修改成功");
        } catch (Exception e) {
            return ApiResponse.error("密码修改失败: " + e.getMessage());
        }
    }
    
    /**
     * 管理员解锁用户
     */
    @PutMapping("/{id}/unlock")
    public ApiResponse<?> unlockUser(@PathVariable Long id) {
        try {
            userService.unlockUser(id);
            return ApiResponse.success("解锁成功");
        } catch (Exception e) {
            return ApiResponse.error("解锁失败: " + e.getMessage());
        }
    }
    
    /**
     * 管理员锁定用户
     */
    @PutMapping("/{id}/lock")
    public ApiResponse<?> lockUser(@PathVariable Long id, @RequestBody LockRequest request, HttpServletRequest httpRequest) {
        try {
            // 获取当前用户
            String username = (String) httpRequest.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            // 检查是否试图锁定自己
            if (currentUser != null && currentUser.getId().equals(id)) {
                return ApiResponse.error("不能锁定自己的账号");
            }
            
            userService.lockUserById(id, request.getReason());
            return ApiResponse.success("锁定成功");
        } catch (Exception e) {
            return ApiResponse.error("锁定失败: " + e.getMessage());
        }
    }
    
    /**
     * 锁定请求DTO
     */
    public static class LockRequest {
        private String reason;
        
        public String getReason() {
            return reason;
        }
        
        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}

