<template>
  <el-drawer
    v-model="visible"
    :title="title"
    size="45%"
    :close-on-click-modal="false"
  >
    <div class="ai-helper">
      <!-- 对话区域 -->
      <div class="chat-messages" ref="messagesRef">
        <div
          v-for="(msg, index) in messages"
          :key="index"
          :class="['message', msg.role]"
        >
          <div class="message-avatar">
            <el-icon v-if="msg.role === 'user'"><User /></el-icon>
            <el-icon v-else><ChatDotRound /></el-icon>
          </div>
          <div class="message-content">
            <div class="message-text" v-html="formatMessage(msg.content)"></div>
            <div class="message-time">{{ msg.time }}</div>
          </div>
        </div>
        
        <!-- 加载中 -->
        <div v-if="loading" class="message assistant">
          <div class="message-avatar">
            <el-icon><ChatDotRound /></el-icon>
          </div>
          <div class="message-content">
            <el-icon class="is-loading"><Loading /></el-icon>
            <span style="margin-left: 8px">AI正在思考中...</span>
          </div>
        </div>
        
        <!-- 空状态 -->
        <el-empty
          v-if="messages.length === 0 && !loading"
          description="有什么可以帮助您的吗？"
          :image-size="120"
        />
      </div>
      
      <!-- 输入区域 -->
      <div class="chat-input">
        <el-input
          v-model="inputMessage"
          type="textarea"
          :rows="3"
          placeholder="请描述您遇到的问题..."
          @keydown.ctrl.enter="handleSend"
        />
        <div class="input-actions">
          <div class="input-hint">按 Ctrl+Enter 发送</div>
          <el-button type="primary" @click="handleSend" :loading="loading">
            <el-icon><Promotion /></el-icon>
            发送
          </el-button>
        </div>
      </div>
    </div>
  </el-drawer>
</template>

<script setup>
import { ref, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { User, ChatDotRound, Loading, Promotion } from '@element-plus/icons-vue'
import api from '@/api'

const props = defineProps({
  modelValue: Boolean,
  type: {
    type: String,
    required: true,
    validator: (value) => ['assignment', 'experiment'].includes(value)
  },
  id: {
    type: Number,
    required: true
  },
  currentContent: {
    type: String,
    default: ''
  },
  errorMessage: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['update:modelValue'])

const visible = ref(false)
const loading = ref(false)
const inputMessage = ref('')
const messages = ref([])
const messagesRef = ref()

const title = ref('AI助教')

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val) {
    // 打开时显示欢迎消息
    if (messages.value.length === 0) {
      const welcomeMsg = props.type === 'assignment' 
        ? '你好！我是AI助教。我已经了解了这个作业的要求，可以帮助你理解题目、提供解题思路。有什么问题吗？'
        : '你好！我是编程助教。我已经了解了这个实验的要求，可以帮助你调试代码、分析错误。有什么问题吗？'
      
      messages.value.push({
        role: 'assistant',
        content: welcomeMsg,
        time: formatTime(new Date())
      })
    }
  }
})

watch(visible, (val) => {
  emit('update:modelValue', val)
})

const handleSend = async () => {
  if (!inputMessage.value.trim() || loading.value) return
  
  const userMessage = inputMessage.value.trim()
  
  // 添加用户消息
  messages.value.push({
    role: 'user',
    content: userMessage,
    time: formatTime(new Date())
  })
  
  inputMessage.value = ''
  scrollToBottom()
  
  // 调用AI接口
  loading.value = true
  try {
    const endpoint = props.type === 'assignment' ? '/ai/help-assignment' : '/ai/help-experiment'
    const requestData = props.type === 'assignment' 
      ? {
          assignmentId: props.id,
          currentContent: props.currentContent,
          question: userMessage
        }
      : {
          experimentId: props.id,
          currentCode: props.currentContent,
          errorMessage: props.errorMessage,
          question: userMessage
        }
    
    const response = await api.post(endpoint, requestData)
    
    if (response.data.code === 200) {
      messages.value.push({
        role: 'assistant',
        content: response.data.data.response,
        time: formatTime(new Date())
      })
      scrollToBottom()
    } else {
      ElMessage.error(response.data.message || 'AI助手请求失败')
    }
  } catch (error) {
    console.error('AI助手错误:', error)
    ElMessage.error('AI助手暂时无法响应，请稍后再试')
  } finally {
    loading.value = false
  }
}

const formatMessage = (content) => {
  // 简单的Markdown格式化
  return content
    .replace(/```(\w+)?\n([\s\S]*?)```/g, '<pre><code>$2</code></pre>')
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\n/g, '<br>')
}

const formatTime = (date) => {
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${hours}:${minutes}`
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}
</script>

<style scoped>
.ai-helper {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 60px);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background-color: #f5f7fa;
}

.message {
  display: flex;
  margin-bottom: 20px;
  animation: fadeIn 0.3s ease-in;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.message.user .message-avatar {
  background-color: #409eff;
  color: white;
  margin-left: 12px;
}

.message.assistant .message-avatar {
  background-color: #67c23a;
  color: white;
  margin-right: 12px;
}

.message-content {
  max-width: 70%;
  background-color: white;
  padding: 12px 16px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.message.user .message-content {
  background-color: #409eff;
  color: white;
}

.message-text {
  line-height: 1.6;
  word-wrap: break-word;
}

.message-text :deep(code) {
  background-color: #f0f0f0;
  padding: 2px 6px;
  border-radius: 3px;
  font-family: 'Courier New', monospace;
  font-size: 0.9em;
}

.message.user .message-text :deep(code) {
  background-color: rgba(255, 255, 255, 0.2);
  color: white;
}

.message-text :deep(pre) {
  background-color: #282c34;
  color: #abb2bf;
  padding: 12px;
  border-radius: 4px;
  overflow-x: auto;
  margin: 8px 0;
}

.message-text :deep(pre code) {
  background-color: transparent;
  padding: 0;
  color: inherit;
}

.message-time {
  margin-top: 8px;
  font-size: 12px;
  opacity: 0.6;
}

.chat-input {
  padding: 20px;
  background-color: white;
  border-top: 1px solid #e4e7ed;
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
}

.input-hint {
  font-size: 12px;
  color: #909399;
}
</style>
