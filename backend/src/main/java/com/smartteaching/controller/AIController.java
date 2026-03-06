package com.smartteaching.controller;

import com.smartteaching.dto.ApiResponse;
import com.smartteaching.entity.AIConversation;
import com.smartteaching.entity.AIMessage;
import com.smartteaching.entity.User;
import com.smartteaching.repository.AIConversationRepository;
import com.smartteaching.repository.AIMessageRepository;
import com.smartteaching.service.AIService;
import com.smartteaching.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AIController {
    @Autowired
    private AIService aiService;
    @Autowired
    private UserService userService;
    @Autowired
    private AIConversationRepository conversationRepository;
    @Autowired
    private AIMessageRepository messageRepository;

    /**
     * 获取当前用户的会话列表
     */
    @GetMapping("/conversations")
    public ApiResponse<List<AIConversation>> getConversations(HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            List<AIConversation> conversations = conversationRepository.findByStudent_Id(currentUser.getId());
            return ApiResponse.success(conversations);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取会话列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取会话的消息历史
     */
    @GetMapping("/conversations/{id}/messages")
    public ApiResponse<List<AIMessage>> getMessages(@PathVariable Long id, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            // 验证会话属于当前用户
            AIConversation conversation = conversationRepository.findById(id).orElse(null);
            if (conversation == null) {
                return ApiResponse.error("会话不存在");
            }
            if (!conversation.getStudent().getId().equals(currentUser.getId())) {
                return ApiResponse.error("无权访问该会话");
            }
            
            List<AIMessage> messages = messageRepository.findByConversation_IdOrderByCreateTime(id);
            return ApiResponse.success(messages);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取消息历史失败: " + e.getMessage());
        }
    }
    
    /**
     * 发送消息
     */
    @PostMapping("/chat")
    public ApiResponse<?> chat(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        try {
            String username = (String) httpRequest.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            String message = (String) request.get("message");
            if (message == null || message.trim().isEmpty()) {
                return ApiResponse.error("消息不能为空");
            }
            
            Long conversationId = request.get("conversationId") != null ? 
                Long.valueOf(request.get("conversationId").toString()) : null;
            
            String response = aiService.chat(message, conversationId, currentUser.getId());
            
            Map<String, Object> result = new HashMap<>();
            result.put("response", response);
            result.put("conversationId", conversationId);
            
            return ApiResponse.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("发送消息失败: " + e.getMessage());
        }
    }

    /**
     * 分析作业
     */
    @PostMapping("/analyze-assignment")
    public ApiResponse<?> analyzeAssignment(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        try {
            String username = (String) httpRequest.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            Long assignmentId = Long.valueOf(request.get("assignmentId").toString());
            String analysis = aiService.analyzeAssignment(assignmentId, currentUser.getId());
            
            Map<String, Object> result = new HashMap<>();
            result.put("analysis", analysis);
            return ApiResponse.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("分析失败: " + e.getMessage());
        }
    }
    
    /**
     * 上下文感知AI助手 - 作业辅导
     */
    @PostMapping("/help-assignment")
    public ApiResponse<?> helpWithAssignment(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        try {
            String username = (String) httpRequest.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            Long assignmentId = Long.valueOf(request.get("assignmentId").toString());
            String currentContent = request.get("currentContent") != null ? 
                request.get("currentContent").toString() : "";
            String question = request.get("question") != null ? 
                request.get("question").toString() : "我遇到了困难，请给我一些建议";
            
            String response = aiService.helpWithAssignment(assignmentId, currentContent, question, currentUser.getId());
            
            Map<String, Object> result = new HashMap<>();
            result.put("response", response);
            return ApiResponse.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("AI助手失败: " + e.getMessage());
        }
    }
    
    /**
     * 上下文感知AI助手 - 实验辅导
     */
    @PostMapping("/help-experiment")
    public ApiResponse<?> helpWithExperiment(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        try {
            String username = (String) httpRequest.getAttribute("username");
            User currentUser = userService.findByUsername(username).orElse(null);
            
            if (currentUser == null) {
                return ApiResponse.error("未登录");
            }
            
            Long experimentId = Long.valueOf(request.get("experimentId").toString());
            String currentCode = request.get("currentCode") != null ? 
                request.get("currentCode").toString() : "";
            String errorMessage = request.get("errorMessage") != null ? 
                request.get("errorMessage").toString() : "";
            String question = request.get("question") != null ? 
                request.get("question").toString() : "我的代码遇到了问题，请帮我分析";
            
            String response = aiService.helpWithExperiment(experimentId, currentCode, errorMessage, question, currentUser.getId());
            
            Map<String, Object> result = new HashMap<>();
            result.put("response", response);
            return ApiResponse.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("AI助手失败: " + e.getMessage());
        }
    }
}




