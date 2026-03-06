package com.smartteaching.dto;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class BatchImportResult {
    private int total;           // 总记录数
    private int success;         // 成功数量
    private int failure;         // 失败数量
    private List<ImportError> errors = new ArrayList<>();  // 错误列表
    
    @Data
    public static class ImportError {
        private int row;          // 行号（从1开始）
        private String studentId; // 学号
        private String message;   // 错误信息
    }
}



