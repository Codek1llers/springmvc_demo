package com.smartteaching.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Judge0 代码执行服务
 * 使用 Judge0 CE（Community Edition）公共API进行代码编译和执行
 */
@Service
public class Judge0Service {
    
    // Judge0 CE API地址
    private static final String JUDGE0_API_URL = "https://judge0-ce.p.rapidapi.com";
    
    // RapidAPI密钥
    private static final String RAPIDAPI_KEY = "d1e15302bdmsh993da2e44fffa8dp1f8365jsn3e0f3ab80692";
    private static final String RAPIDAPI_HOST = "judge0-ce.p.rapidapi.com";
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    
    public Judge0Service() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }
    
    /**
     * 语言ID映射
     */
    public static class LanguageId {
        public static final int JAVA = 62;          // Java (OpenJDK 13.0.1)
        public static final int PYTHON = 71;        // Python 3.8.1
        public static final int CPP = 54;           // C++ (GCC 9.2.0)
        public static final int C = 50;             // C (GCC 9.2.0)
        public static final int JAVASCRIPT = 63;    // JavaScript (Node.js 12.14.0)
        public static final int CSHARP = 51;        // C# (Mono 6.6.0.161)
        public static final int GO = 60;            // Go (1.13.5)
        public static final int RUST = 73;          // Rust (1.40.0)
        
        public static int getLanguageId(String language) {
            if (language == null) return JAVA;
            
            switch (language.toLowerCase()) {
                case "python":
                    return PYTHON;
                case "cpp":
                case "c++":
                    return CPP;
                case "c":
                    return C;
                case "javascript":
                case "js":
                    return JAVASCRIPT;
                case "csharp":
                case "c#":
                    return CSHARP;
                case "go":
                case "golang":
                    return GO;
                case "rust":
                    return RUST;
                case "java":
                default:
                    return JAVA;
            }
        }
    }
    
    /**
     * 执行代码
     * @param sourceCode 源代码
     * @param language 编程语言
     * @param stdin 标准输入（测试用例）
     * @return 执行结果
     */
    public ExecutionResult executeCode(String sourceCode, String language, String stdin) {
        try {
            System.out.println("========== Judge0 代码执行开始 ==========");
            System.out.println("语言: " + language);
            System.out.println("代码长度: " + sourceCode.length());
            System.out.println("输入: " + (stdin != null ? stdin : "无"));
            
            // 检查是否配置了API Key
            if ("your-rapidapi-key-here".equals(RAPIDAPI_KEY)) {
                System.out.println("⚠️ 未配置Judge0 API Key，使用模拟模式");
                return simulateExecution(sourceCode, language, stdin);
            }
            
            // 1. 提交代码
            String token = submitCode(sourceCode, language, stdin);
            if (token == null) {
                return createErrorResult("提交代码失败");
            }
            
            System.out.println("提交成功，token: " + token);
            
            // 2. 轮询获取结果（最多等待10秒）
            ExecutionResult result = null;
            for (int i = 0; i < 20; i++) {
                Thread.sleep(500); // 等待500ms
                result = getSubmissionResult(token);
                if (result != null && result.isCompleted()) {
                    break;
                }
            }
            
            if (result == null) {
                return createErrorResult("获取执行结果超时");
            }
            
            System.out.println("执行完成，状态: " + result.getStatus());
            System.out.println("========== Judge0 代码执行结束 ==========");
            
            return result;
            
        } catch (Exception e) {
            System.err.println("代码执行异常: " + e.getMessage());
            e.printStackTrace();
            return createErrorResult("执行异常: " + e.getMessage());
        }
    }
    
    /**
     * 提交代码到Judge0
     */
    private String submitCode(String sourceCode, String language, String stdin) {
        try {
            String url = JUDGE0_API_URL + "/submissions?base64_encoded=true&wait=false";
            
            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("language_id", LanguageId.getLanguageId(language));
            requestBody.put("source_code", encodeBase64(sourceCode));
            if (stdin != null && !stdin.isEmpty()) {
                requestBody.put("stdin", encodeBase64(stdin));
            }
            
            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-RapidAPI-Key", RAPIDAPI_KEY);
            headers.set("X-RapidAPI-Host", RAPIDAPI_HOST);
            
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            
            // 发送POST请求
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            
            if (response.getStatusCode() == HttpStatus.CREATED) {
                JsonNode jsonNode = objectMapper.readTree(response.getBody());
                return jsonNode.get("token").asText();
            }
            
            return null;
            
        } catch (Exception e) {
            System.err.println("提交代码失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 获取提交结果
     */
    private ExecutionResult getSubmissionResult(String token) {
        try {
            String url = JUDGE0_API_URL + "/submissions/" + token + "?base64_encoded=true";
            
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-RapidAPI-Key", RAPIDAPI_KEY);
            headers.set("X-RapidAPI-Host", RAPIDAPI_HOST);
            
            HttpEntity<String> entity = new HttpEntity<>(headers);
            
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            
            if (response.getStatusCode() == HttpStatus.OK) {
                return parseExecutionResult(response.getBody());
            }
            
            return null;
            
        } catch (Exception e) {
            System.err.println("获取结果失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 解析执行结果
     */
    private ExecutionResult parseExecutionResult(String jsonResponse) {
        try {
            JsonNode jsonNode = objectMapper.readTree(jsonResponse);
            
            ExecutionResult result = new ExecutionResult();
            
            // 状态信息
            JsonNode statusNode = jsonNode.get("status");
            int statusId = statusNode.get("id").asInt();
            String statusDesc = statusNode.get("description").asText();
            
            result.setStatus(statusDesc);
            result.setCompleted(statusId > 2); // 1和2是处理中状态
            
            // 输出结果
            if (jsonNode.has("stdout") && !jsonNode.get("stdout").isNull()) {
                result.setOutput(decodeBase64(jsonNode.get("stdout").asText()));
            }
            
            // 编译错误
            if (jsonNode.has("compile_output") && !jsonNode.get("compile_output").isNull()) {
                result.setCompileError(decodeBase64(jsonNode.get("compile_output").asText()));
            }
            
            // 运行时错误
            if (jsonNode.has("stderr") && !jsonNode.get("stderr").isNull()) {
                result.setRuntimeError(decodeBase64(jsonNode.get("stderr").asText()));
            }
            
            // 执行时间和内存
            if (jsonNode.has("time") && !jsonNode.get("time").isNull()) {
                result.setTime(jsonNode.get("time").asDouble());
            }
            if (jsonNode.has("memory") && !jsonNode.get("memory").isNull()) {
                result.setMemory(jsonNode.get("memory").asInt());
            }
            
            // 判断是否成功
            result.setSuccess(statusId == 3); // 3表示Accepted
            
            return result;
            
        } catch (Exception e) {
            System.err.println("解析结果失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 模拟执行（当未配置API Key时）
     */
    private ExecutionResult simulateExecution(String sourceCode, String language, String stdin) {
        ExecutionResult result = new ExecutionResult();
        result.setCompleted(true);
        
        if (sourceCode.length() < 50) {
            result.setSuccess(false);
            result.setStatus("Compilation Error");
            result.setCompileError("代码长度不足，请完善代码逻辑");
            return result;
        }
        
        // 70%概率成功
        boolean success = Math.random() < 0.7;
        
        if (success) {
            result.setSuccess(true);
            result.setStatus("Accepted");
            result.setOutput("Hello World\n运行成功（模拟）");
            result.setTime(0.5);
            result.setMemory(2048);
        } else {
            result.setSuccess(false);
            result.setStatus("Runtime Error");
            result.setRuntimeError("NullPointerException: 空指针异常（模拟）");
            result.setTime(0.3);
            result.setMemory(1024);
        }
        
        return result;
    }
    
    /**
     * Base64编码
     */
    private String encodeBase64(String str) {
        return Base64.getEncoder().encodeToString(str.getBytes());
    }
    
    /**
     * Base64解码
     */
    private String decodeBase64(String str) {
        try {
            return new String(Base64.getDecoder().decode(str));
        } catch (Exception e) {
            return str;
        }
    }
    
    /**
     * 创建错误结果
     */
    private ExecutionResult createErrorResult(String message) {
        ExecutionResult result = new ExecutionResult();
        result.setCompleted(true);
        result.setSuccess(false);
        result.setStatus("Error");
        result.setRuntimeError(message);
        return result;
    }
    
    /**
     * 执行结果类
     */
    public static class ExecutionResult {
        private boolean completed;
        private boolean success;
        private String status;
        private String output;
        private String compileError;
        private String runtimeError;
        private Double time;
        private Integer memory;
        
        // Getters and Setters
        public boolean isCompleted() { return completed; }
        public void setCompleted(boolean completed) { this.completed = completed; }
        
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getOutput() { return output; }
        public void setOutput(String output) { this.output = output; }
        
        public String getCompileError() { return compileError; }
        public void setCompileError(String compileError) { this.compileError = compileError; }
        
        public String getRuntimeError() { return runtimeError; }
        public void setRuntimeError(String runtimeError) { this.runtimeError = runtimeError; }
        
        public Double getTime() { return time; }
        public void setTime(Double time) { this.time = time; }
        
        public Integer getMemory() { return memory; }
        public void setMemory(Integer memory) { this.memory = memory; }
    }
}
