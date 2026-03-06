<template>
  <el-dialog
    v-model="dialogVisible"
    title="题目详情"
    width="700px"
  >
    <div v-if="question" class="question-detail">
      <!-- 基本信息 -->
      <div class="info-section">
        <div class="info-row">
          <span class="label">课程：</span>
          <span class="value">{{ question.course?.name || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="label">题型：</span>
          <el-tag>{{ getTypeText(question.type) }}</el-tag>
        </div>
        <div class="info-row">
          <span class="label">难度：</span>
          <el-tag :type="getDifficultyType(question.difficulty)">
            {{ getDifficultyText(question.difficulty) }}
          </el-tag>
        </div>
      </div>

      <!-- 题干 -->
      <div class="content-section">
        <div class="section-title">题干</div>
        <div class="content-text">{{ question.content }}</div>
      </div>

      <!-- 选项（选择题） -->
      <div v-if="hasOptions" class="options-section">
        <div class="section-title">选项</div>
        <div class="options-list">
          <div 
            v-for="(option, key) in parsedOptions" 
            :key="key" 
            class="option-item"
            :class="{ 'correct-option': isCorrectOption(key) }"
          >
            <span class="option-label">{{ key }}.</span>
            <span class="option-content">{{ option }}</span>
            <el-tag v-if="isCorrectOption(key)" type="success" size="small" class="correct-tag">
              正确答案
            </el-tag>
          </div>
        </div>
      </div>

      <!-- 判断题选项 -->
      <div v-if="question.type === 'TRUE_FALSE'" class="options-section">
        <div class="section-title">选项</div>
        <div class="options-list">
          <div 
            class="option-item"
            :class="{ 'correct-option': question.answer === 'A' }"
          >
            <span class="option-label">A.</span>
            <span class="option-content">正确</span>
            <el-tag v-if="question.answer === 'A'" type="success" size="small" class="correct-tag">
              正确答案
            </el-tag>
          </div>
          <div 
            class="option-item"
            :class="{ 'correct-option': question.answer === 'B' }"
          >
            <span class="option-label">B.</span>
            <span class="option-content">错误</span>
            <el-tag v-if="question.answer === 'B'" type="success" size="small" class="correct-tag">
              正确答案
            </el-tag>
          </div>
        </div>
      </div>

      <!-- 答案（填空题、简答题） -->
      <div v-if="showTextAnswer" class="answer-section">
        <div class="section-title">参考答案</div>
        <div class="content-text answer-text">{{ question.answer }}</div>
      </div>

      <!-- 解析 -->
      <div v-if="question.explanation" class="explanation-section">
        <div class="section-title">解析</div>
        <div class="content-text">{{ question.explanation }}</div>
      </div>

      <!-- 关联知识点 -->
      <div v-if="question.knowledgePoints && question.knowledgePoints.length > 0" class="knowledge-section">
        <div class="section-title">关联知识点</div>
        <div class="knowledge-tags">
          <el-tag 
            v-for="kp in question.knowledgePoints" 
            :key="kp.id"
            type="info"
            style="margin-right: 10px"
          >
            {{ kp.name }}
          </el-tag>
        </div>
      </div>

      <!-- 创建时间 -->
      <div class="time-info">
        <span class="time-label">创建时间：</span>
        <span class="time-value">{{ formatTime(question.createTime) }}</span>
      </div>
    </div>

    <template #footer>
      <el-button @click="dialogVisible = false">关闭</el-button>
      <el-button type="primary" @click="handleEdit">编辑</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/api'

const props = defineProps({
  modelValue: Boolean,
  questionId: Number
})

const emit = defineEmits(['update:modelValue', 'edit'])

const dialogVisible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const question = ref(null)

// 解析选项
const parsedOptions = computed(() => {
  if (!question.value?.options) return {}
  try {
    return JSON.parse(question.value.options)
  } catch (e) {
    return {}
  }
})

// 是否有选项
const hasOptions = computed(() => {
  return ['SINGLE_CHOICE', 'MULTIPLE_CHOICE'].includes(question.value?.type)
})

// 是否显示文本答案
const showTextAnswer = computed(() => {
  return ['FILL_BLANK', 'SHORT_ANSWER'].includes(question.value?.type)
})

// 判断是否为正确选项
const isCorrectOption = (key) => {
  if (!question.value) return false
  const answer = question.value.answer
  if (question.value.type === 'SINGLE_CHOICE') {
    return answer === key
  } else if (question.value.type === 'MULTIPLE_CHOICE') {
    return answer.split(',').includes(key)
  }
  return false
}

// 加载题目详情
const loadQuestion = async () => {
  if (!props.questionId) return
  
  try {
    const response = await api.get(`/questions/${props.questionId}`)
    if (response.data.code === 200) {
      question.value = response.data.data
    } else {
      ElMessage.error('加载题目失败')
      dialogVisible.value = false
    }
  } catch (error) {
    ElMessage.error('加载题目失败')
    dialogVisible.value = false
  }
}

// 编辑题目
const handleEdit = () => {
  emit('edit', question.value)
  dialogVisible.value = false
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

// 获取题型文本
const getTypeText = (type) => {
  const map = {
    SINGLE_CHOICE: '单选题',
    MULTIPLE_CHOICE: '多选题',
    TRUE_FALSE: '判断题',
    FILL_BLANK: '填空题',
    SHORT_ANSWER: '简答题'
  }
  return map[type] || type
}

// 获取难度标签类型
const getDifficultyType = (difficulty) => {
  const map = {
    EASY: 'success',
    MEDIUM: 'warning',
    HARD: 'danger'
  }
  return map[difficulty] || 'info'
}

// 获取难度文本
const getDifficultyText = (difficulty) => {
  const map = {
    EASY: '简单',
    MEDIUM: '中等',
    HARD: '困难'
  }
  return map[difficulty] || difficulty
}

// 监听对话框显示
watch(() => props.modelValue, (visible) => {
  if (visible) {
    loadQuestion()
  } else {
    question.value = null
  }
})
</script>

<style scoped>
.question-detail {
  font-size: 14px;
}

.info-section {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 6px;
  margin-bottom: 20px;
}

.info-row {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}

.info-row:last-child {
  margin-bottom: 0;
}

.label {
  font-weight: 600;
  color: #606266;
  min-width: 80px;
}

.value {
  color: #303133;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 2px solid #409eff;
}

.content-section,
.options-section,
.answer-section,
.explanation-section,
.knowledge-section {
  margin-bottom: 20px;
}

.content-text {
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
}

.answer-text {
  background: #f0f9ff;
  padding: 12px;
  border-radius: 6px;
  border-left: 3px solid #409eff;
}

.options-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.option-item {
  display: flex;
  align-items: center;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
  transition: all 0.3s;
}

.option-item:hover {
  background: #ecf5ff;
}

.correct-option {
  background: #f0f9ff;
  border-color: #409eff;
}

.option-label {
  font-weight: 600;
  color: #409eff;
  margin-right: 10px;
  min-width: 24px;
}

.option-content {
  flex: 1;
  color: #606266;
}

.correct-tag {
  margin-left: 10px;
}

.knowledge-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.time-info {
  margin-top: 20px;
  padding-top: 15px;
  border-top: 1px dashed #dcdfe6;
  font-size: 13px;
  color: #909399;
}

.time-label {
  font-weight: 600;
}

.time-value {
  margin-left: 5px;
}
</style>
