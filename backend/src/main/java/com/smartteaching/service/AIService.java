package com.smartteaching.service;

import com.smartteaching.entity.AIConversation;
import com.smartteaching.entity.AIMessage;
import com.smartteaching.entity.Assignment;
import com.smartteaching.entity.Experiment;
import com.smartteaching.entity.User;
import com.smartteaching.repository.AIConversationRepository;
import com.smartteaching.repository.AIMessageRepository;
import com.smartteaching.repository.AssignmentRepository;
import com.smartteaching.repository.ExperimentRepository;
import com.smartteaching.repository.UserRepository;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AIService {
    @Value("${spring.ai.openai.api-key:}")
    private String apiKey;
    
    @Value("${spring.ai.openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;
    
    @Value("${spring.ai.openai.model:gpt-3.5-turbo}")
    private String model;

    @Autowired
    private AIConversationRepository conversationRepository;
    @Autowired
    private AIMessageRepository messageRepository;
    @Autowired
    private AssignmentRepository assignmentRepository;
    @Autowired
    private ExperimentRepository experimentRepository;
    @Autowired
    private UserRepository userRepository;

    private WebClient webClient;
    
    // 初始化WebClient，使用配置的base-url
    private WebClient getWebClient() {
        if (webClient == null) {
            webClient = WebClient.builder()
                    .baseUrl(baseUrl)
                    .build();
        }
        return webClient;
    }

    @Transactional
    public String chat(String userMessage, Long conversationId, Long studentId) {
        AIConversation conversation;
        if (conversationId != null) {
            conversation = conversationRepository.findById(conversationId).orElse(null);
        } else {
            conversation = new AIConversation();
            User student = userRepository.findById(studentId).orElse(null);
            if (student == null) {
                throw new RuntimeException("学生不存在");
            }
            conversation.setStudent(student);
            conversation.setTitle(userMessage.length() > 20 ? userMessage.substring(0, 20) : userMessage);
            conversation = conversationRepository.save(conversation);
        }

        // 构建消息列表
        List<Map<String, String>> messages = new ArrayList<>();
        
        // 如果有作业上下文，添加系统消息
        if (conversation.getAssignment() != null) {
            Assignment assignment = conversation.getAssignment();
            Map<String, String> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", "你是一个教学助手。作业题目：" + assignment.getTitle() + "\n作业要求：" + assignment.getDescription());
            messages.add(systemMsg);
        }

        // 添加历史消息（不包括当前消息）
        List<AIMessage> historyMessages = messageRepository.findByConversation_IdOrderByCreateTime(conversation.getId());
        for (AIMessage msg : historyMessages) {
            Map<String, String> msgMap = new HashMap<>();
            msgMap.put("role", msg.getRole() == AIMessage.MessageRole.USER ? "user" : "assistant");
            msgMap.put("content", msg.getContent());
            messages.add(msgMap);
        }

        // 添加当前用户消息
        Map<String, String> currentMsg = new HashMap<>();
        currentMsg.put("role", "user");
        currentMsg.put("content", userMessage);
        messages.add(currentMsg);

        // 保存用户消息
        AIMessage userMsg = new AIMessage();
        userMsg.setConversation(conversation);
        userMsg.setRole(AIMessage.MessageRole.USER);
        userMsg.setContent(userMessage);
        messageRepository.save(userMsg);

        // 调用OpenAI API
        String response = callOpenAI(messages);

        // 保存AI回复
        AIMessage aiMsg = new AIMessage();
        aiMsg.setConversation(conversation);
        aiMsg.setRole(AIMessage.MessageRole.ASSISTANT);
        aiMsg.setContent(response);
        messageRepository.save(aiMsg);

        return response;
    }

    public String analyzeAssignment(Long assignmentId, Long studentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId).orElse(null);
        if (assignment == null) {
            throw new RuntimeException("作业不存在");
        }

        String prompt = "请帮我解析以下作业题目：\n" +
                "题目：" + assignment.getTitle() + "\n" +
                "要求：" + assignment.getDescription() + "\n" +
                "请提供详细的解题思路和步骤。";

        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> msg = new HashMap<>();
        msg.put("role", "user");
        msg.put("content", prompt);
        messages.add(msg);

        return callOpenAI(messages);
    }
    
    /**
     * 作业辅导 - 根据学生当前作答情况给出建议
     */
    public String helpWithAssignment(Long assignmentId, String currentContent, String question, Long studentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId).orElse(null);
        if (assignment == null) {
            throw new RuntimeException("作业不存在");
        }
        
        // 构建上下文感知的提示词
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个教学助手，请根据以下信息给出建议：\n\n");
        prompt.append("作业信息：\n");
        prompt.append("题目：").append(assignment.getTitle()).append("\n");
        prompt.append("要求：").append(assignment.getDescription()).append("\n\n");
        
        if (currentContent != null && !currentContent.trim().isEmpty()) {
            prompt.append("学生当前的作答：\n").append(currentContent).append("\n\n");
        }
        
        prompt.append("学生的问题：").append(question).append("\n\n");
        prompt.append("请给出建设性的指导，不要直接给出答案，而是帮助学生思考和学习。");
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> systemMsg = new HashMap<>();
        systemMsg.put("role", "system");
        systemMsg.put("content", "你是一个专业的教学助手，擅长通过启发式教学帮助学生解决问题。你不会直接给出答案，而是引导学生思考。");
        messages.add(systemMsg);
        
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", prompt.toString());
        messages.add(userMsg);
        
        return callOpenAI(messages);
    }
    
    /**
     * 实验辅导 - 根据代码和错误信息给出建议
     */
    public String helpWithExperiment(Long experimentId, String currentCode, String errorMessage, String question, Long studentId) {
        Experiment experiment = experimentRepository.findById(experimentId).orElse(null);
        if (experiment == null) {
            throw new RuntimeException("实验不存在");
        }
        
        // 构建上下文感知的提示词
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个编程教学助手，请根据以下信息给出建议：\n\n");
        prompt.append("实验信息：\n");
        prompt.append("标题：").append(experiment.getTitle()).append("\n");
        prompt.append("要求：").append(experiment.getRequirement()).append("\n\n");
        
        if (currentCode != null && !currentCode.trim().isEmpty()) {
            prompt.append("学生当前的代码：\n```\n").append(currentCode).append("\n```\n\n");
        }
        
        if (errorMessage != null && !errorMessage.trim().isEmpty()) {
            prompt.append("错误信息：\n").append(errorMessage).append("\n\n");
        }
        
        prompt.append("学生的问题：").append(question).append("\n\n");
        prompt.append("请分析问题所在，给出解决思路和建议，但不要直接给出完整代码。");
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> systemMsg = new HashMap<>();
        systemMsg.put("role", "system");
        systemMsg.put("content", "你是一个编程教学助手，擅长帮助学生调试代码和理解错误。你会分析问题，给出调试建议，但不会直接给出完整的代码解答。");
        messages.add(systemMsg);
        
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", prompt.toString());
        messages.add(userMsg);
        
        return callOpenAI(messages);
    }

    private String callOpenAI(List<Map<String, String>> messages) {
        if (apiKey == null || apiKey.isEmpty()) {
            return "AI功能未配置，请在配置文件中设置 spring.ai.openai.api-key";
        }

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model); // 使用配置的model
        requestBody.put("messages", messages);
        requestBody.put("temperature", 0.7);

        try {
            OpenAIResponse response = getWebClient().post() // 使用getWebClient()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(OpenAIResponse.class)
                    .block();

            if (response != null && response.getChoices() != null && !response.getChoices().isEmpty()) {
                return response.getChoices().get(0).getMessage().getContent();
            }
            return "AI响应为空";
        } catch (Exception e) {
            e.printStackTrace();
            return "调用AI服务失败: " + e.getMessage();
        }
    }

    @Data
    private static class OpenAIResponse {
        private List<Choice> choices;
    }

    @Data
    private static class Choice {
        private Message message;
    }

    @Data
    private static class Message {
        private String role;
        private String content;
    }
}
