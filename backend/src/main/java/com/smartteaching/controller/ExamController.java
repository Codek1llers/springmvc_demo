package com.smartteaching.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartteaching.dto.ApiResponse;
import com.smartteaching.entity.Course;
import com.smartteaching.entity.Exam;
import com.smartteaching.entity.ExamQuestion;
import com.smartteaching.entity.ExamResult;
import com.smartteaching.entity.Question;
import com.smartteaching.entity.SchoolClass;
import com.smartteaching.entity.User;
import com.smartteaching.repository.CourseRepository;
import com.smartteaching.repository.ExamRepository;
import com.smartteaching.repository.ExamResultRepository;
import com.smartteaching.repository.QuestionRepository;
import com.smartteaching.repository.ClassRepository;
import com.smartteaching.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/exams")
public class ExamController {
    @Autowired
    private ExamRepository examRepository;
    @Autowired
    private ExamResultRepository examResultRepository;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private ClassRepository classRepository;
    @Autowired
    private QuestionRepository questionRepository;
    @Autowired
    private UserService userService;

    @GetMapping
    public ApiResponse<List<Exam>> list(@RequestParam(required = false) Long courseId,
                                        @RequestParam(required = false) String status) {
        try {
            List<Exam> exams;
            if (courseId != null) {
                exams = examRepository.findByCourseId(courseId);
            } else {
                exams = examRepository.findAll();
            }

            // 根据状态筛选
            if (status != null) {
                LocalDateTime now = LocalDateTime.now();
                if ("NOT_STARTED".equals(status)) {
                    exams = examRepository.findNotStartedExams(now);
                } else if ("IN_PROGRESS".equals(status)) {
                    exams = examRepository.findInProgressExams(now);
                } else if ("ENDED".equals(status)) {
                    exams = examRepository.findEndedExams(now);
                }
            }

            return ApiResponse.success(exams);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("加载考试列表失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<Exam> getById(@PathVariable Long id, HttpServletRequest request) {
        try {
            Exam exam = examRepository.findById(id).orElse(null);
            if (exam == null) {
                return ApiResponse.error("考试不存在");
            }
            
            // 获取当前用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            // 学生在考试开始前不能查看题目
            if (currentUser != null && currentUser.getRole() == User.UserRole.STUDENT) {
                LocalDateTime now = LocalDateTime.now();
                if (exam.getStartTime() != null && now.isBefore(exam.getStartTime())) {
                    // 返回基本信息，但隐藏题目
                    Exam limitedExam = new Exam();
                    limitedExam.setId(exam.getId());
                    limitedExam.setName(exam.getName());
                    limitedExam.setStartTime(exam.getStartTime());
                    limitedExam.setEndTime(exam.getEndTime());
                    limitedExam.setDuration(exam.getDuration());
                    limitedExam.setCourse(exam.getCourse());
                    limitedExam.setClassEntity(exam.getClassEntity());
                    limitedExam.setExamQuestions(null); // 隐藏题目
                    return ApiResponse.success(limitedExam);
                }
            }
            
            return ApiResponse.success(exam);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("加载考试详情失败: " + e.getMessage());
        }
    }

    @PostMapping
    public ApiResponse<Exam> create(@RequestBody Exam exam, HttpServletRequest request) {
        try {
            // 验证用户权限
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以创建考试");
            }
            
            // 加载课程和班级实体
            if (exam.getCourse() != null && exam.getCourse().getId() != null) {
                Course course = courseRepository.findById(exam.getCourse().getId()).orElse(null);
                if (course == null) {
                    return ApiResponse.error("课程不存在");
                }
                
                // 验证教师权限：只能为自己教授的课程创建考试
                if (course.getTeacher() == null || !course.getTeacher().getId().equals(currentUser.getId())) {
                    return ApiResponse.error("只能为自己教授的课程创建考试");
                }
                
                exam.setCourse(course);
            }
            
            if (exam.getClassEntity() != null && exam.getClassEntity().getId() != null) {
                SchoolClass schoolClass = classRepository.findById(exam.getClassEntity().getId()).orElse(null);
                if (schoolClass == null) {
                    return ApiResponse.error("班级不存在");
                }
                
                // 验证班级是否属于该课程
                Course examCourse = exam.getCourse();
                if (examCourse != null) {
                    boolean classInCourse = examCourse.getClasses().stream()
                        .anyMatch(c -> c.getId().equals(schoolClass.getId()));
                    if (!classInCourse) {
                        return ApiResponse.error("该班级不属于选择的课程");
                    }
                }
                
                exam.setClassEntity(schoolClass);
            }
            
            // 处理考试题目
            List<ExamQuestion> examQuestions = new ArrayList<>();
            if (exam.getExamQuestions() != null && !exam.getExamQuestions().isEmpty()) {
                for (ExamQuestion examQuestion : exam.getExamQuestions()) {
                    if (examQuestion.getQuestion() != null && examQuestion.getQuestion().getId() != null) {
                        Question question = questionRepository.findById(examQuestion.getQuestion().getId()).orElse(null);
                        if (question != null) {
                            ExamQuestion newExamQuestion = new ExamQuestion();
                            newExamQuestion.setQuestion(question);
                            newExamQuestion.setScore(examQuestion.getScore());
                            newExamQuestion.setOrderIndex(examQuestion.getOrderIndex());
                            newExamQuestion.setExam(exam);
                            examQuestions.add(newExamQuestion);
                        }
                    }
                }
            }
            
            exam.setExamQuestions(examQuestions);
            
            // 保存考试
            Exam savedExam = examRepository.save(exam);
            return ApiResponse.success(savedExam);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("创建失败: " + e.getMessage());
        }
    }

    /**
     * 更新考试（仅未开始的考试可以编辑）
     */
    @PutMapping("/{id}")
    public ApiResponse<Exam> update(@PathVariable Long id, @RequestBody Exam exam, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以编辑考试");
            }
            
            Exam existing = examRepository.findById(id).orElse(null);
            if (existing == null) {
                return ApiResponse.error("考试不存在");
            }
            
            // 检查考试是否已开始
            LocalDateTime now = LocalDateTime.now();
            if (existing.getStartTime() != null && now.isAfter(existing.getStartTime())) {
                return ApiResponse.error("考试已开始，不能编辑");
            }
            
            // 更新字段
            existing.setName(exam.getName());
            existing.setStartTime(exam.getStartTime());
            existing.setEndTime(exam.getEndTime());
            existing.setDuration(exam.getDuration());
            
            if (exam.getCourse() != null && exam.getCourse().getId() != null) {
                Course course = courseRepository.findById(exam.getCourse().getId()).orElse(null);
                if (course != null) {
                    existing.setCourse(course);
                }
            }
            
            if (exam.getClassEntity() != null && exam.getClassEntity().getId() != null) {
                SchoolClass schoolClass = classRepository.findById(exam.getClassEntity().getId()).orElse(null);
                if (schoolClass != null) {
                    existing.setClassEntity(schoolClass);
                }
            }
            
            return ApiResponse.success(examRepository.save(existing));
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("更新失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除考试（仅未开始的考试可以删除）
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以删除考试");
            }
            
            Exam exam = examRepository.findById(id).orElse(null);
            if (exam == null) {
                return ApiResponse.error("考试不存在");
            }
            
            // 检查考试是否已开始
            LocalDateTime now = LocalDateTime.now();
            if (exam.getStartTime() != null && now.isAfter(exam.getStartTime())) {
                return ApiResponse.error("考试已开始，不能删除。如需取消请等待考试结束后处理。");
            }
            
            // 检查是否有提交记录
            List<ExamResult> results = examResultRepository.findByExamId(id);
            if (results != null && !results.isEmpty()) {
                return ApiResponse.error(String.format("该考试已有%d个学生提交，不能删除。", results.size()));
            }
            
            examRepository.deleteById(id);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("删除失败: " + e.getMessage());
        }
    }

    @PostMapping("/{id}/submit")
    public ApiResponse<ExamResult> submit(@PathVariable Long id, @RequestBody ExamResult result, HttpServletRequest request) {
        try {
            // 获取当前用户
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.STUDENT) {
                return ApiResponse.error("只有学生可以提交考试");
            }
            
            Exam exam = examRepository.findById(id).orElse(null);
            if (exam == null) {
                return ApiResponse.error("考试不存在");
            }
            
            // 检查考试是否已开始
            LocalDateTime now = LocalDateTime.now();
            if (exam.getStartTime() != null && now.isBefore(exam.getStartTime())) {
                return ApiResponse.error("考试还未开始，无法提交");
            }
            
            // 检查考试是否已结束
            if (exam.getEndTime() != null && now.isAfter(exam.getEndTime())) {
                return ApiResponse.error("考试已结束，无法提交");
            }
            
            // 检查是否已提交过
            ExamResult existingResult = examResultRepository.findByExamIdAndStudentId(id, currentUser.getId());
            if (existingResult != null) {
                return ApiResponse.error("您已经提交过该考试，不能重复提交");
            }
            
            result.setExam(exam);
            result.setStudent(currentUser);
            result.setSubmitTime(LocalDateTime.now());
            
            return ApiResponse.success(examResultRepository.save(result));
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("提交失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/results")
    public ApiResponse<List<ExamResult>> getResults(@PathVariable Long id) {
        return ApiResponse.success(examResultRepository.findByExamId(id));
    }
    
    /**
     * 批改主观题
     */
    @PutMapping("/results/{resultId}/grade")
    public ApiResponse<ExamResult> gradeSubjectiveQuestions(
        @PathVariable Long resultId, 
        @RequestBody ExamResult gradeData,
        HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = null;
            if (username != null) {
                currentUser = userService.findByUsername(username).orElse(null);
            }
            
            if (currentUser == null || currentUser.getRole() != User.UserRole.TEACHER) {
                return ApiResponse.error("只有教师可以批改试卷");
            }
            
            ExamResult result = examResultRepository.findById(resultId).orElse(null);
            if (result == null) {
                return ApiResponse.error("考试结果不存在");
            }
            
            // 检查是否已批改，如果是，记录重新批改操作
            if (result.getGraded() != null && result.getGraded()) {
                System.out.println("试卷ID " + resultId + " 已经批改过，正在执行重新批改操作");
            }
            
            // 更新主观题得分
            result.setSubjectiveScores(gradeData.getSubjectiveScores());
            
            // 重新计算总分
            int totalScore = 0;
            Exam exam = result.getExam();
            
            // 确保exam和题目已加载
            if (exam.getExamQuestions() == null || exam.getExamQuestions().isEmpty()) {
                exam = examRepository.findById(exam.getId()).orElse(null);
            }
            
            // 获取学生答案
            String answersJson = result.getAnswers();
            Object[] studentAnswers = new Object[0];
            try {
                ObjectMapper mapper = new ObjectMapper();
                studentAnswers = mapper.readValue(answersJson, Object[].class);
            } catch (Exception e) {
                e.printStackTrace();
                return ApiResponse.error("解析学生答案失败");
            }
            
            // 获取主观题得分
            Map<String, Integer> subjectiveScoresMap = new HashMap<>();
            if (gradeData.getSubjectiveScores() != null) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    TypeReference<Map<String, Integer>> typeRef = 
                        new TypeReference<Map<String, Integer>>() {};
                    subjectiveScoresMap = mapper.readValue(gradeData.getSubjectiveScores(), typeRef);
                } catch (Exception e) {
                    return ApiResponse.error("主观题得分格式错误");
                }
            }
            
            // 计算总分：客观题自动评分 + 主观题手动评分
            for (int i = 0; i < exam.getExamQuestions().size(); i++) {
                ExamQuestion examQuestion = exam.getExamQuestions().get(i);
                Question.QuestionType questionType = examQuestion.getQuestion().getType();
                
                if (questionType == Question.QuestionType.SHORT_ANSWER || 
                    questionType == Question.QuestionType.FILL_BLANK) {
                    // 主观题：使用教师批改的分数
                    Integer score = subjectiveScoresMap.get(String.valueOf(i));
                    if (score != null) {
                        totalScore += score;
                    }
                } else {
                    // 客观题：自动评分
                    if (i < studentAnswers.length) {
                        Object studentAnswerObj = studentAnswers[i];
                        String correctAnswer = examQuestion.getQuestion().getAnswer();
                        
                        if (questionType == Question.QuestionType.SINGLE_CHOICE || 
                            questionType == Question.QuestionType.TRUE_FALSE) {
                            // 单选题和判断题：直接比较
                            String studentAnswer = studentAnswerObj != null ? studentAnswerObj.toString() : "";
                            if (studentAnswer.equals(correctAnswer)) {
                                totalScore += examQuestion.getScore();
                            }
                        } else if (questionType == Question.QuestionType.MULTIPLE_CHOICE) {
                            // 多选题处理：答案是数组
                            try {
                                List<String> studentAnswerList;
                                if (studentAnswerObj instanceof List) {
                                    studentAnswerList = (List<String>) studentAnswerObj;
                                } else {
                                    ObjectMapper mapper = new ObjectMapper();
                                    studentAnswerList = mapper.readValue(studentAnswerObj.toString(), 
                                        new TypeReference<List<String>>() {});
                                }
                                
                                String[] studentAnswerArray = studentAnswerList.toArray(new String[0]);
                                Arrays.sort(studentAnswerArray);
                                String studentAnswerSorted = String.join(",", studentAnswerArray);
                                
                                String[] correctAnswerArray = correctAnswer.split(",");
                                Arrays.sort(correctAnswerArray);
                                String correctAnswerSorted = String.join(",", correctAnswerArray);
                                
                                if (studentAnswerSorted.equals(correctAnswerSorted)) {
                                    totalScore += examQuestion.getScore();
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                                // 忽略解析错误
                            }
                        }
                    }
                }
            }
            
            result.setObtainedScore(totalScore);
            result.setGraded(true); // 标记为已批改
            ExamResult savedResult = examResultRepository.save(result);
            
            return ApiResponse.success(savedResult);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("批改失败: " + e.getMessage());
        }
    }
}




