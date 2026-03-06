package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.dto.BatchImportResult;
import com.smartteaching.entity.Course;
import com.smartteaching.entity.Question;
import com.smartteaching.repository.QuestionRepository;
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
@RequestMapping("/questions")
public class QuestionController {
    @Autowired
    private QuestionRepository questionRepository;

    @GetMapping
    public ApiResponse<List<Question>> list(@RequestParam(required = false) Long courseId,
                                           @RequestParam(required = false) String type,
                                           @RequestParam(required = false) String difficulty) {
        List<Question> questions;
        
        // 同时有courseId和type
        if (courseId != null && type != null && difficulty != null) {
            questions = questionRepository.findByCourseIdAndTypeAndDifficulty(
                courseId, 
                Question.QuestionType.valueOf(type),
                Question.DifficultyLevel.valueOf(difficulty)
            );
        } else if (courseId != null && type != null) {
            questions = questionRepository.findByCourseIdAndType(
                courseId, 
                Question.QuestionType.valueOf(type)
            );
        } else if (courseId != null && difficulty != null) {
            questions = questionRepository.findByCourseIdAndDifficulty(
                courseId, 
                Question.DifficultyLevel.valueOf(difficulty)
            );
        } else if (type != null && difficulty != null) {
            questions = questionRepository.findByTypeAndDifficulty(
                Question.QuestionType.valueOf(type),
                Question.DifficultyLevel.valueOf(difficulty)
            );
        } else if (courseId != null) {
            questions = questionRepository.findByCourseId(courseId);
        } else if (type != null) {
            questions = questionRepository.findByType(
                Question.QuestionType.valueOf(type)
            );
        } else if (difficulty != null) {
            questions = questionRepository.findByDifficulty(
                Question.DifficultyLevel.valueOf(difficulty)
            );
        } else {
            questions = questionRepository.findAll();
        }
        
        return ApiResponse.success(questions);
    }

    @GetMapping("/{id}")
    public ApiResponse<Question> getById(@PathVariable Long id) {
        return ApiResponse.success(questionRepository.findById(id).orElse(null));
    }

    @PostMapping
    public ApiResponse<Question> create(@RequestBody Question question) {
        return ApiResponse.success(questionRepository.save(question));
    }

    @PutMapping("/{id}")
    public ApiResponse<Question> update(@PathVariable Long id, @RequestBody Question question) {
        question.setId(id);
        return ApiResponse.success(questionRepository.save(question));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        questionRepository.deleteById(id);
        return ApiResponse.success(null);
    }
    
    /**
     * 下载Excel导入模板
     * GET /api/questions/import-template
     */
    @GetMapping("/import-template")
    public ResponseEntity<Resource> downloadTemplate() {
        try {
            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("题目信息");
            
            // 创建表头
            Row headerRow = sheet.createRow(0);
            String[] headers = {
                    "课程ID",
                    "题型（SINGLE_CHOICE/MULTIPLE_CHOICE/TRUE_FALSE/FILL_BLANK/SHORT_ANSWER）",
                    "题干",
                    "选项A（选择题必填）",
                    "选项B（选择题必填）",
                    "选项C（可空）",
                    "选项D（可空）",
                    "正确答案（单选：A; 多选：A,B; 判断：A或B; 填空/简答：文本）",
                    "解析（可空）",
                    "难度（EASY/MEDIUM/HARD）"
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
                sheet.setColumnWidth(i, 20 * 256);
            }
            
            // 创建示例数据行（单选题）
            Row example1 = sheet.createRow(1);
            example1.createCell(0).setCellValue("1");
            example1.createCell(1).setCellValue("SINGLE_CHOICE");
            example1.createCell(2).setCellValue("Java中哪个关键字用于定义类？");
            example1.createCell(3).setCellValue("class");
            example1.createCell(4).setCellValue("interface");
            example1.createCell(5).setCellValue("extends");
            example1.createCell(6).setCellValue("implements");
            example1.createCell(7).setCellValue("A");
            example1.createCell(8).setCellValue("class关键字用于定义类");
            example1.createCell(9).setCellValue("EASY");
            
            // 创建示例数据行（多选题）
            Row example2 = sheet.createRow(2);
            example2.createCell(0).setCellValue("1");
            example2.createCell(1).setCellValue("MULTIPLE_CHOICE");
            example2.createCell(2).setCellValue("下列哪些是Java的基本数据类型？");
            example2.createCell(3).setCellValue("int");
            example2.createCell(4).setCellValue("double");
            example2.createCell(5).setCellValue("String");
            example2.createCell(6).setCellValue("boolean");
            example2.createCell(7).setCellValue("A,B,D");
            example2.createCell(8).setCellValue("int、double、boolean是基本数据类型，String是引用类型");
            example2.createCell(9).setCellValue("MEDIUM");
            
            // 创建示例数据行（判断题）
            Row example3 = sheet.createRow(3);
            example3.createCell(0).setCellValue("1");
            example3.createCell(1).setCellValue("TRUE_FALSE");
            example3.createCell(2).setCellValue("Java是面向对象的编程语言");
            example3.createCell(3).setCellValue("正确");
            example3.createCell(4).setCellValue("错误");
            example3.createCell(5).setCellValue("");
            example3.createCell(6).setCellValue("");
            example3.createCell(7).setCellValue("A");
            example3.createCell(8).setCellValue("Java支持面向对象编程");
            example3.createCell(9).setCellValue("EASY");
            
            // 转换为字节数组
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            workbook.close();
            
            ByteArrayResource resource = new ByteArrayResource(outputStream.toByteArray());
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=question_import_template.xlsx")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(resource);
        } catch (Exception e) {
            throw new RuntimeException("生成模板失败: " + e.getMessage());
        }
    }
    
    /**
     * Excel批量导入题目
     * POST /api/questions/batch-import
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
            
            BatchImportResult result = importQuestionsFromExcel(file);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error("导入失败: " + e.getMessage());
        }
    }
    
    /**
     * 从 Excel 导入题目
     */
    private BatchImportResult importQuestionsFromExcel(MultipartFile file) throws Exception {
        BatchImportResult result = new BatchImportResult();
        
        Workbook workbook = new XSSFWorkbook(file.getInputStream());
        Sheet sheet = workbook.getSheetAt(0);
        
        // 跳过表头，从第2行开始（索埰1）
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            
            result.setTotal(result.getTotal() + 1);
            
            try {
                // 读取Excel数据
                String courseIdStr = getCellValue(row.getCell(0));
                String typeStr = getCellValue(row.getCell(1));
                String content = getCellValue(row.getCell(2));
                String optionA = getCellValue(row.getCell(3));
                String optionB = getCellValue(row.getCell(4));
                String optionC = getCellValue(row.getCell(5));
                String optionD = getCellValue(row.getCell(6));
                String answer = getCellValue(row.getCell(7));
                String explanation = getCellValue(row.getCell(8));
                String difficultyStr = getCellValue(row.getCell(9));
                
                // 验证必填字段
                if (courseIdStr == null || courseIdStr.trim().isEmpty()) {
                    addImportError(result, i + 1, "", "课程ID不能为空");
                    continue;
                }
                if (typeStr == null || typeStr.trim().isEmpty()) {
                    addImportError(result, i + 1, content, "题型不能为空");
                    continue;
                }
                if (content == null || content.trim().isEmpty()) {
                    addImportError(result, i + 1, "", "题干不能为空");
                    continue;
                }
                if (answer == null || answer.trim().isEmpty()) {
                    addImportError(result, i + 1, content, "答案不能为空");
                    continue;
                }
                
                // 解析课程ID
                Long courseId;
                try {
                    courseId = Long.parseLong(courseIdStr.trim());
                } catch (NumberFormatException e) {
                    addImportError(result, i + 1, content, "课程ID格式错误");
                    continue;
                }
                
                // 验证题型
                Question.QuestionType type;
                try {
                    type = Question.QuestionType.valueOf(typeStr.trim().toUpperCase());
                } catch (IllegalArgumentException e) {
                    addImportError(result, i + 1, content, "题型无效，必须是: SINGLE_CHOICE/MULTIPLE_CHOICE/TRUE_FALSE/FILL_BLANK/SHORT_ANSWER");
                    continue;
                }
                
                // 验证难度
                Question.DifficultyLevel difficulty = Question.DifficultyLevel.MEDIUM;
                if (difficultyStr != null && !difficultyStr.trim().isEmpty()) {
                    try {
                        difficulty = Question.DifficultyLevel.valueOf(difficultyStr.trim().toUpperCase());
                    } catch (IllegalArgumentException e) {
                        addImportError(result, i + 1, content, "难度无效，必须是: EASY/MEDIUM/HARD");
                        continue;
                    }
                }
                
                // 构建选项JSON（仅选择题）
                String optionsJson = null;
                if (type == Question.QuestionType.SINGLE_CHOICE || 
                    type == Question.QuestionType.MULTIPLE_CHOICE ||
                    type == Question.QuestionType.TRUE_FALSE) {
                    
                    if (optionA == null || optionA.trim().isEmpty() ||
                        optionB == null || optionB.trim().isEmpty()) {
                        addImportError(result, i + 1, content, "选择题必须提供至少两个选项");
                        continue;
                    }
                    
                    StringBuilder options = new StringBuilder("{");
                    options.append("\"A\":\"").append(optionA.trim()).append("\"");
                    options.append(",\"B\":\"").append(optionB.trim()).append("\"");
                    if (optionC != null && !optionC.trim().isEmpty()) {
                        options.append(",\"C\":\"").append(optionC.trim()).append("\"");
                    }
                    if (optionD != null && !optionD.trim().isEmpty()) {
                        options.append(",\"D\":\"").append(optionD.trim()).append("\"");
                    }
                    options.append("}");
                    optionsJson = options.toString();
                }
                
                // 创建题目实体
                Question question = new Question();
                Course course = new Course();
                course.setId(courseId);
                question.setCourse(course);
                question.setType(type);
                question.setContent(content.trim());
                question.setOptions(optionsJson);
                question.setAnswer(answer.trim());
                question.setExplanation(explanation != null && !explanation.trim().isEmpty() ? explanation.trim() : null);
                question.setDifficulty(difficulty);
                
                questionRepository.save(question);
                result.setSuccess(result.getSuccess() + 1);
                
            } catch (Exception e) {
                addImportError(result, i + 1, "", "处理失败: " + e.getMessage());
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
    
    private void addImportError(BatchImportResult result, int row, String content, String message) {
        BatchImportResult.ImportError error = new BatchImportResult.ImportError();
        error.setRow(row);
        error.setStudentId(content != null && content.length() > 30 ? content.substring(0, 30) + "..." : content);
        error.setMessage(message);
        result.getErrors().add(error);
    }
}




