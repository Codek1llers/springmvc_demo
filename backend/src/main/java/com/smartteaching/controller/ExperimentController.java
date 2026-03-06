package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.entity.*;
import com.smartteaching.repository.*;
import com.smartteaching.service.UserService;
import com.smartteaching.service.Judge0Service;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/experiments")
public class ExperimentController {
    @Autowired
    private ExperimentRepository experimentRepository;
    @Autowired
    private ExperimentSubmissionRepository submissionRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private ClassRepository classRepository;
    @Autowired
    private Judge0Service judge0Service;

    /**
     * 获取实验列表
     */
    @GetMapping
    public ApiResponse<List<Experiment>> list(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String status, // 状态筛选: ongoing, expired
            HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            List<Experiment> experiments;
            if (courseId != null) {
                experiments = experimentRepository.findByCourseId(courseId);
            } else if (classId != null) {
                experiments = experimentRepository.findByClassEntityId(classId);
            } else {
                experiments = experimentRepository.findAll();
            }
            
            // 根据状态过滤
            if (status != null && !status.isEmpty()) {
                LocalDateTime now = LocalDateTime.now();
                if ("ongoing".equals(status)) {
                    experiments = experiments.stream()
                        .filter(e -> e.getDeadline() == null || e.getDeadline().isAfter(now))
                        .toList();
                } else if ("expired".equals(status)) {
                    experiments = experiments.stream()
                        .filter(e -> e.getDeadline() != null && e.getDeadline().isBefore(now))
                        .toList();
                }
            }
            
            // 如果是学生，为每个实验附加提交状态
            if (currentUser != null && currentUser.getRole() == User.UserRole.STUDENT) {
                for (Experiment experiment : experiments) {
                    Optional<ExperimentSubmission> latestSubmission = 
                        submissionRepository.findLatestByExperimentIdAndStudentId(experiment.getId(), currentUser.getId());
                    
                    if (latestSubmission.isPresent()) {
                        // 将提交状态存储在实验的一个临时字段中（需要使用DTO，这里简化处理）
                        experiment.getSubmissions().clear();
                        experiment.getSubmissions().add(latestSubmission.get());
                    }
                }
            }
                
            return ApiResponse.success(experiments);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取实验列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取实验详情
     */
    @GetMapping("/{id}")
    public ApiResponse<Experiment> getById(@PathVariable Long id) {
        try {
            Optional<Experiment> experiment = experimentRepository.findById(id);
            if (experiment.isEmpty()) {
                return ApiResponse.error("实验不存在");
            }
            return ApiResponse.success(experiment.get());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取实验详情失败: " + e.getMessage());
        }
    }

    /**
     * 创建实验（教师）
     */
    @PostMapping
    public ApiResponse<Experiment> create(@RequestBody Experiment experiment, HttpServletRequest request) {
        try {
            System.out.println("========== 开始创建实验 ==========");
            System.out.println("实验名称: " + experiment.getTitle());
            
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                System.out.println("权限验证失败");
                return ApiResponse.error("只有教师可以创建实验");
            }
            
            System.out.println("当前用户: " + currentUser.getUsername() + " (教师)");
            
            // 验证课程和班级
            if (experiment.getCourse() != null && experiment.getCourse().getId() != null) {
                Course course = courseRepository.findById(experiment.getCourse().getId()).orElse(null);
                if (course == null) {
                    System.out.println("课程不存在: " + experiment.getCourse().getId());
                    return ApiResponse.error("课程不存在");
                }
                experiment.setCourse(course);
                System.out.println("课程: " + course.getName());
            }
            
            if (experiment.getClassEntity() != null && experiment.getClassEntity().getId() != null) {
                SchoolClass schoolClass = classRepository.findById(experiment.getClassEntity().getId()).orElse(null);
                if (schoolClass == null) {
                    System.out.println("班级不存在: " + experiment.getClassEntity().getId());
                    return ApiResponse.error("班级不存在");
                }
                experiment.setClassEntity(schoolClass);
                System.out.println("班级: " + schoolClass.getName());
            }
            
            System.out.println("开始保存实验...");
            Experiment saved = experimentRepository.save(experiment);
            System.out.println("实验保存成功，ID: " + saved.getId());
            System.out.println("========== 创建实验完成 ==========");
            
            return ApiResponse.success(saved);
        } catch (Exception e) {
            System.err.println("创建实验失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("创建实验失败: " + e.getMessage());
        }
    }
    
    /**
     * 更新实验（教师）
     */
    @PutMapping("/{id}")
    public ApiResponse<Experiment> update(@PathVariable Long id, @RequestBody Experiment experiment, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以更新实验");
            }
            
            Optional<Experiment> existing = experimentRepository.findById(id);
            if (existing.isEmpty()) {
                return ApiResponse.error("实验不存在");
            }
            
            Experiment exp = existing.get();
            exp.setTitle(experiment.getTitle());
            exp.setDescription(experiment.getDescription());
            exp.setRequirement(experiment.getRequirement());
            exp.setTestCases(experiment.getTestCases());
            exp.setDeadline(experiment.getDeadline());
            
            if (experiment.getCourse() != null && experiment.getCourse().getId() != null) {
                Course course = courseRepository.findById(experiment.getCourse().getId()).orElse(null);
                if (course != null) {
                    exp.setCourse(course);
                }
            }
            
            if (experiment.getClassEntity() != null && experiment.getClassEntity().getId() != null) {
                SchoolClass schoolClass = classRepository.findById(experiment.getClassEntity().getId()).orElse(null);
                if (schoolClass != null) {
                    exp.setClassEntity(schoolClass);
                }
            }
            
            Experiment saved = experimentRepository.save(exp);
            return ApiResponse.success(saved);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("更新实验失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除实验（教师）
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以删除实验");
            }
            
            if (!experimentRepository.existsById(id)) {
                return ApiResponse.error("实验不存在");
            }
            
            experimentRepository.deleteById(id);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("删除实验失败: " + e.getMessage());
        }
    }

    /**
     * 提交实验代码（学生）
     */
    @PostMapping("/{id}/submit")
    public ApiResponse<ExperimentSubmission> submit(
            @PathVariable Long id, 
            @RequestBody ExperimentSubmission submission,
            HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            Optional<Experiment> experimentOpt = experimentRepository.findById(id);
            if (experimentOpt.isEmpty()) {
                return ApiResponse.error("实验不存在");
            }
            
            Experiment experiment = experimentOpt.get();
            
            // 检查是否已过截止时间
            if (experiment.getDeadline() != null && LocalDateTime.now().isAfter(experiment.getDeadline())) {
                return ApiResponse.error("实验已截止，无法提交");
            }
            
            submission.setExperiment(experiment);
            submission.setStudent(currentUser);
            
            // 使用Judge0真实编译执行代码
            executeCodeWithJudge0(submission, experiment);
            
            ExperimentSubmission saved = submissionRepository.save(submission);
            return ApiResponse.success(saved);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("提交失败: " + e.getMessage());
        }
    }
    
    /**
     * 使用Judge0真实编译执行代码
     */
    private void executeCodeWithJudge0(ExperimentSubmission submission, Experiment experiment) {
        System.out.println("========== 开始Judge0代码执行 ==========");
        System.out.println("实验: " + experiment.getTitle());
        System.out.println("语言: " + submission.getLanguage());
        System.out.println("代码长度: " + submission.getCode().length());
        
        submission.setStatus(ExperimentSubmission.SubmissionStatus.COMPILING);
        
        try {
            // 解析测试用例JSON
            String testCasesJson = experiment.getTestCases();
            if (testCasesJson == null || testCasesJson.trim().isEmpty()) {
                // 没有测试用例,只编译执行一次
                runWithoutTestCases(submission);
                return;
            }
            
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            java.util.List<java.util.Map<String, String>> testCases = mapper.readValue(
                testCasesJson, 
                new com.fasterxml.jackson.core.type.TypeReference<java.util.List<java.util.Map<String, String>>>() {}
            );
            
            System.out.println("测试用例数量: " + testCases.size());
            
            // 执行所有测试用例
            boolean allPassed = true;
            StringBuilder testResultBuilder = new StringBuilder();
            
            for (int i = 0; i < testCases.size(); i++) {
                java.util.Map<String, String> testCase = testCases.get(i);
                String input = testCase.get("input");
                String expectedOutput = testCase.get("expectedOutput");
                
                System.out.println("测试用例 " + (i + 1) + " - 输入: " + input);
                System.out.println("测试用例 " + (i + 1) + " - 期望输出: " + expectedOutput);
                
                // 调用Judge0执行代码
                Judge0Service.ExecutionResult result = judge0Service.executeCode(
                    submission.getCode(),
                    submission.getLanguage(),
                    input
                );
                
                // 检查编译错误
                if (result.getCompileError() != null && !result.getCompileError().isEmpty()) {
                    submission.setStatus(ExperimentSubmission.SubmissionStatus.COMPILE_ERROR);
                    submission.setCompileResult("编译失败\n\n" + result.getCompileError());
                    submission.setExecutionResult("未执行（编译失败）");
                    submission.setTestResult(String.format(
                        "❌ 编译错误\n\n" +
                        "代码无法编译通过,请检查以下问题:\n" +
                        "1. 语法错误(如缺少分号、括号不匹配)\n" +
                        "2. 变量未声明或类型错误\n" +
                        "3. 函数调用错误\n" +
                        "4. 头文件缺失或拼写错误\n\n" +
                        "详细错误信息:\n%s",
                        result.getCompileError()
                    ));
                    System.out.println("编译失败: " + result.getCompileError());
                    return;
                }
                
                // 检查运行时错误
                if (result.getRuntimeError() != null && !result.getRuntimeError().isEmpty()) {
                    submission.setStatus(ExperimentSubmission.SubmissionStatus.EXECUTION_ERROR);
                    submission.setCompileResult("编译成功");
                    submission.setExecutionResult("执行失败\n\n" + result.getRuntimeError());
                    
                    String errorDetail = result.getRuntimeError();
                    if (errorDetail == null || errorDetail.trim().isEmpty()) {
                        errorDetail = "程序异常退出,未返回具体错误信息";
                    }
                    
                    submission.setTestResult(String.format(
                        "❌ 运行时错误 - 测试用例 %d\n\n" +
                        "程序在运行时崩溃,可能的原因:\n" +
                        "1. 数组越界访问\n" +
                        "2. 空指针引用\n" +
                        "3. 除零错误\n" +
                        "4. 栈溢出(递归过深或局部变量过大)\n" +
                        "5. 内存访问错误\n" +
                        "6. 段错误(Segmentation Fault)\n\n" +
                        "测试输入:\n%s\n\n" +
                        "期望输出:\n%s\n\n" +
                        "详细错误信息:\n%s\n\n" +
                        "调试建议:\n" +
                        "- 使用这个输入在本地IDE/编译器调试\n" +
                        "- 检查scanf格式字符串是否正确(必须用英文引号)\n" +
                        "- 检查变量是否正确初始化\n" +
                        "- 检查数组下标是否越界\n" +
                        "- 使用printf调试,输出中间变量的值",
                        (i + 1),
                        input != null ? input : "(无)",
                        expectedOutput != null ? expectedOutput : "(无)",
                        errorDetail
                    ));
                    System.out.println("执行失败: " + errorDetail);
                    return;
                }
                
                // 检查Judge0状态码
                if (!result.isSuccess() && result.getStatus() != null && !result.getStatus().equals("Accepted")) {
                    submission.setStatus(ExperimentSubmission.SubmissionStatus.EXECUTION_ERROR);
                    submission.setCompileResult("编译成功");
                    submission.setExecutionResult(String.format("执行状态: %s", result.getStatus()));
                    
                    submission.setTestResult(String.format(
                        "❌ 执行失败 - 测试用例 %d\n\n" +
                        "Judge0状态: %s\n\n" +
                        "测试输入:\n%s\n\n" +
                        "期望输出:\n%s\n\n" +
                        "实际输出:\n%s\n\n" +
                        "可能的问题:\n" +
                        "- 程序超时(Time Limit Exceeded)\n" +
                        "- 内存超限(Memory Limit Exceeded)\n" +
                        "- 运行时错误但没有详细信息\n" +
                        "- 输出格式不正确",
                        (i + 1),
                        result.getStatus(),
                        input != null ? input : "(无)",
                        expectedOutput != null ? expectedOutput : "(无)",
                        result.getOutput() != null ? result.getOutput() : "(无输出)"
                    ));
                    System.out.println("执行失败,状态: " + result.getStatus());
                    return;
                }
                
                // 比对输出
                String actualOutput = result.getOutput();
                if (actualOutput != null) {
                    actualOutput = actualOutput.trim();
                }
                String expected = expectedOutput != null ? expectedOutput.trim() : "";
                
                boolean passed = actualOutput != null && actualOutput.equals(expected);
                
                testResultBuilder.append("测试用例 ").append(i + 1).append(": ");
                if (passed) {
                    testResultBuilder.append("✓ 通过\n");
                    System.out.println("测试用例 " + (i + 1) + " 通过");
                } else {
                    testResultBuilder.append("✗ 未通过\n");
                    testResultBuilder.append("  输入: ").append(input).append("\n");
                    testResultBuilder.append("  期望输出: ").append(expected).append("\n");
                    testResultBuilder.append("  实际输出: ").append(actualOutput != null ? actualOutput : "(无输出)").append("\n");
                    allPassed = false;
                    System.out.println("测试用例 " + (i + 1) + " 未通过");
                }
                testResultBuilder.append("\n");
                
                // 记录第一个测试用例的执行时间和内存
                if (i == 0) {
                    submission.setCompileResult("编译成功");
                    submission.setExecutionResult(String.format(
                        "程序执行成功\n执行时间: %.2fs\n内存使用: %dKB",
                        result.getTime() != null ? result.getTime() : 0.0,
                        result.getMemory() != null ? result.getMemory() : 0
                    ));
                }
            }
            
            // 设置最终状态
            if (allPassed) {
                submission.setStatus(ExperimentSubmission.SubmissionStatus.PASSED);
                testResultBuilder.insert(0, "所有测试用例通过 ✓\n\n");
            } else {
                submission.setStatus(ExperimentSubmission.SubmissionStatus.FAILED);
                testResultBuilder.insert(0, "部分测试用例未通过 ✗\n\n");
            }
            
            submission.setTestResult(testResultBuilder.toString());
            System.out.println("最终状态: " + submission.getStatus());
            
        } catch (Exception e) {
            System.err.println("测试用例解析失败: " + e.getMessage());
            e.printStackTrace();
            submission.setStatus(ExperimentSubmission.SubmissionStatus.FAILED);
            submission.setCompileResult("系统错误");
            submission.setExecutionResult("测试用例解析失败");
            submission.setTestResult("测试用例格式错误: " + e.getMessage());
        }
        
        System.out.println("========== Judge0代码执行完成 ==========");
    }
    
    /**
     * 没有测试用例时的执行逻辑
     */
    private void runWithoutTestCases(ExperimentSubmission submission) {
        Judge0Service.ExecutionResult result = judge0Service.executeCode(
            submission.getCode(),
            submission.getLanguage(),
            ""
        );
        
        if (result.getCompileError() != null && !result.getCompileError().isEmpty()) {
            submission.setStatus(ExperimentSubmission.SubmissionStatus.COMPILE_ERROR);
            submission.setCompileResult("编译失败\n" + result.getCompileError());
            submission.setExecutionResult("未执行（编译失败）");
            submission.setTestResult("未测试（编译失败）");
        } else if (result.getRuntimeError() != null && !result.getRuntimeError().isEmpty()) {
            submission.setStatus(ExperimentSubmission.SubmissionStatus.EXECUTION_ERROR);
            submission.setCompileResult("编译成功");
            submission.setExecutionResult("执行失败\n" + result.getRuntimeError());
            submission.setTestResult("未测试（执行失败）");
        } else {
            submission.setStatus(ExperimentSubmission.SubmissionStatus.PASSED);
            submission.setCompileResult("编译成功");
            submission.setExecutionResult(String.format(
                "程序执行成功\n执行时间: %.2fs\n内存使用: %dKB\n\n输出:\n%s",
                result.getTime() != null ? result.getTime() : 0.0,
                result.getMemory() != null ? result.getMemory() : 0,
                result.getOutput() != null ? result.getOutput() : "(无输出)"
            ));
            submission.setTestResult("无测试用例，仅验证编译和执行");
        }
    }

    /**
     * 获取实验的所有提交记录（教师）
     */
    @GetMapping("/{id}/submissions")
    public ApiResponse<List<ExperimentSubmission>> getSubmissions(
            @PathVariable Long id, 
            HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以查看所有提交");
            }
            
            List<ExperimentSubmission> submissions = submissionRepository.findByExperimentId(id);
            return ApiResponse.success(submissions);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取提交记录失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取学生自己的最新提交记录
     */
    @GetMapping("/{id}/my-submission")
    public ApiResponse<ExperimentSubmission> getMySubmission(
            @PathVariable Long id,
            HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            // 获取最新的一次提交记录
            Optional<ExperimentSubmission> submission = submissionRepository.findLatestByExperimentIdAndStudentId(id, currentUser.getId());
            return ApiResponse.success(submission.orElse(null));
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取提交记录失败: " + e.getMessage());
        }
    }
}




