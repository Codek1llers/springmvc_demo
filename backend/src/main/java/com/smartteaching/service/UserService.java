package com.smartteaching.service;

import com.smartteaching.dto.BatchImportResult;
import com.smartteaching.dto.LoginRequest;
import com.smartteaching.dto.RegisterRequest;
import com.smartteaching.entity.User;
import com.smartteaching.repository.UserRepository;
import com.smartteaching.util.PasswordUtil;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private StringRedisTemplate redisTemplate;

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public User findById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    public User login(LoginRequest request) {
        Optional<User> userOpt = userRepository.findByUsername(request.getUsername());
        if (userOpt.isEmpty()) {
            // 用户不存在
            return null;
        }
        User user = userOpt.get();
        
        // 检查密码是否匹配
        boolean passwordMatches = PasswordUtil.matches(request.getPassword(), user.getPassword());
        if (!passwordMatches) {
            // 密码不匹配
            return null;
        }
        
        // 登录成功，返回用户（不限制角色，管理员、教师、学生都可以登录）
        return user;
    }

    @Transactional(rollbackFor = Exception.class)
    public User registerTeacher(RegisterRequest request) {
        logger.info("开始注册教师 - 用户名: {}", request.getUsername());
        
        // 验证必填字段
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            logger.error("注册失败：用户名为空");
            throw new RuntimeException("用户名不能为空");
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            logger.error("注册失败：密码为空");
            throw new RuntimeException("密码不能为空");
        }
        if (request.getRealName() == null || request.getRealName().trim().isEmpty()) {
            logger.error("注册失败：真实姓名为空");
            throw new RuntimeException("真实姓名不能为空");
        }
        
        String username = request.getUsername().trim();
        String teacherId = request.getTeacherId() != null ? request.getTeacherId().trim() : null;
        
        // 使用单个查询检查所有冲突
        if (userRepository.existsByUsernameOrTeacherId(username, teacherId)) {
            Optional<User> existingUser = userRepository.findByUsername(username);
            if (existingUser.isPresent()) {
                logger.warn("注册失败：用户名已存在 - {}", username);
                throw new RuntimeException("用户名已存在");
            }
            if (teacherId != null && !teacherId.isEmpty()) {
                Optional<User> existingTeacher = userRepository.findByTeacherId(teacherId);
                if (existingTeacher.isPresent()) {
                    logger.warn("注册失败：工号已存在 - {}", teacherId);
                    throw new RuntimeException("工号已存在");
                }
            }
        }

        try {
            // 创建用户对象
            User user = new User();
            user.setUsername(username);
            user.setPassword(PasswordUtil.encode(request.getPassword()));
            user.setRole(User.UserRole.TEACHER);
            user.setRealName(request.getRealName().trim());
            user.setEmail(request.getEmail() != null && !request.getEmail().trim().isEmpty() 
                ? request.getEmail().trim() : null);
            user.setPhone(request.getPhone() != null && !request.getPhone().trim().isEmpty() 
                ? request.getPhone().trim() : null);
            user.setTeacherId(teacherId);
            
            logger.debug("准备保存用户 - 用户名: {}, 角色: {}", user.getUsername(), user.getRole());
            
            // 保存到数据库
            User savedUser = userRepository.save(user);
            
            logger.info("教师注册成功 - 用户名: {}, ID: {}, 工号: {}", 
                savedUser.getUsername(), savedUser.getId(), savedUser.getTeacherId());
            
            return savedUser;
        } catch (RuntimeException e) {
            logger.error("教师注册失败（业务异常）: {}", e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            logger.error("教师注册失败（系统异常）: {}", e.getMessage(), e);
            throw new RuntimeException("注册失败: " + e.getMessage(), e);
        }
    }

    @Transactional
    public BatchImportResult batchImportStudents(MultipartFile file) throws IOException {
        BatchImportResult result = new BatchImportResult();
        
        // 根据文件扩展名选择不同的Workbook实现
        String filename = file.getOriginalFilename();
        Workbook workbook;
        if (filename != null && filename.endsWith(".xlsx")) {
            workbook = new XSSFWorkbook(file.getInputStream());
        } else {
            workbook = new HSSFWorkbook(file.getInputStream());
        }
        
        Sheet sheet = workbook.getSheetAt(0);
        
        // 跳过表头，从第2行开始（索引1）
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            
            result.setTotal(result.getTotal() + 1);
            
            try {
                // 读取Excel数据（列索引从0开始）
                String studentId = getCellValue(row.getCell(0));  // 学号
                String realName = getCellValue(row.getCell(1));   // 姓名
                String username = getCellValue(row.getCell(2));   // 用户名（可空，默认=姓名）
                String password = getCellValue(row.getCell(3));   // 密码（可空，默认=学号）
                String email = getCellValue(row.getCell(4));      // 邮箱（可空）
                String phone = getCellValue(row.getCell(5));      // 手机号（可空）
                
                // 验证必填字段：学号、姓名
                if (studentId == null || studentId.trim().isEmpty()) {
                    addError(result, i + 1, studentId, "学号不能为空");
                    continue;
                }
                if (realName == null || realName.trim().isEmpty()) {
                    addError(result, i + 1, studentId, "姓名不能为空");
                    continue;
                }
                
                // 用户名默认使用姓名
                if (username == null || username.trim().isEmpty()) {
                    username = realName;
                }
                
                // 密码默认使用学号
                if (password == null || password.trim().isEmpty()) {
                    password = studentId;
                }
                
                // 检查学号是否已存在
                if (userRepository.existsByStudentId(studentId.trim())) {
                    addError(result, i + 1, studentId, "学号已存在");
                    continue;
                }
                
                // 检查用户名是否已存在
                if (userRepository.existsByUsername(username.trim())) {
                    addError(result, i + 1, studentId, "用户名已存在");
                    continue;
                }
                
                // 创建学生用户
                User student = new User();
                student.setStudentId(studentId.trim());
                student.setUsername(username.trim());
                // 密码使用学号（或Excel中指定的密码）进行加密存储
                student.setPassword(PasswordUtil.encode(password.trim()));
                student.setRole(User.UserRole.STUDENT);
                student.setRealName(realName != null ? realName.trim() : null);
                student.setEmail(email != null && !email.trim().isEmpty() ? email.trim() : null);
                student.setPhone(phone != null && !phone.trim().isEmpty() ? phone.trim() : null);
                
                userRepository.save(student);
                result.setSuccess(result.getSuccess() + 1);
                
            } catch (Exception e) {
                addError(result, i + 1, "", "处理失败: " + e.getMessage());
            }
        }
        
        workbook.close();
        result.setFailure(result.getTotal() - result.getSuccess());
        return result;
    }
    
    private String getCellValue(Cell cell) {
        if (cell == null) {
            return null;
        }
        CellType cellType = cell.getCellType();
        
        // POI 5.x 中，公式单元格需要先获取计算后的值类型
        if (cellType == CellType.FORMULA) {
            cellType = cell.getCachedFormulaResultType();
        }
        
        switch (cellType) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    // 处理数字，避免科学计数法
                    double numericValue = cell.getNumericCellValue();
                    if (numericValue == (long) numericValue) {
                        return String.valueOf((long) numericValue);
                    } else {
                        return String.valueOf(numericValue);
                    }
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case BLANK:
                return null;
            default:
                return null;
        }
    }
    
    private void addError(BatchImportResult result, int row, String studentId, String message) {
        BatchImportResult.ImportError error = new BatchImportResult.ImportError();
        error.setRow(row);
        error.setStudentId(studentId != null ? studentId : "");
        error.setMessage(message);
        result.getErrors().add(error);
    }

    public List<User> getStudentsByClass(Long classId) {
        // 获取班级学生列表
        return null;
    }
    
    @Transactional
    public void lockUser(String username, String reason) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setLocked(true);
            user.setLockedTime(java.time.LocalDateTime.now());
            user.setLockReason(reason);
            userRepository.save(user);
        }
    }
    
    /**
     * 管理员主动锁定用户（通过用户ID）
     */
    @Transactional
    public void lockUserById(Long userId, String reason) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        user.setLocked(true);
        user.setLockedTime(java.time.LocalDateTime.now());
        user.setLockReason(reason != null && !reason.trim().isEmpty() ? reason : "管理员锁定");
        userRepository.save(user);
    }
    
    @Transactional
    public void unlockUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        // 解锁账户
        user.setLocked(false);
        user.setLockedTime(null);
        user.setLockReason(null);
        
        // 重置密码为工号（教师）或学号（学生）
        String defaultPassword;
        if (user.getRole() == User.UserRole.TEACHER && user.getTeacherId() != null) {
            defaultPassword = user.getTeacherId();
        } else if (user.getRole() == User.UserRole.STUDENT && user.getStudentId() != null) {
            defaultPassword = user.getStudentId();
        } else {
            // 如果没有工号/学号，使用用户名作为默认密码
            defaultPassword = user.getUsername();
        }
        
        // 使用PasswordUtil加密密码
        user.setPassword(PasswordUtil.encode(defaultPassword));
        
        userRepository.save(user);
        
        // 清除Redis中的登录失败记录
        String failKey = "login:fail:" + user.getUsername();
        redisTemplate.delete(failKey);
    }
    
    public List<User> findLockedUsers() {
        return userRepository.findByLocked(true);
    }
}


