<template>
  <div class="exam-take">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>{{ exam?.name }}</span>
          <div class="timer">
            <el-icon><Clock /></el-icon>
            <span :class="{ 'time-warning': timeRemaining <= 5 * 60 }">
              剩余时间：{{ formatTimeRemaining }}
            </span>
          </div>
        </div>
      </template>

      <div v-if="exam && !submitted">
        <!-- 考试说明 -->
        <el-alert
          title="考试说明"
          type="info"
          :closable="false"
          style="margin-bottom: 20px;"
        >
          <p>1. 本次考试时长 {{ exam.duration }} 分钟，请合理安排答题时间</p>
          <p>2. 答案会自动保存，请放心答题</p>
          <p>3. 提交后不可修改，请仔细检查</p>
          <p>4. 时间到后将自动提交</p>
        </el-alert>

        <!-- 答题卡 -->
        <el-card class="answer-card" shadow="never">
          <div class="answer-grid">
            <div
              v-for="(question, index) in exam.examQuestions"
              :key="question.id"
              class="answer-item"
              :class="{
                'answered': hasAnswer(index),
                'current': currentQuestionIndex === index
              }"
              @click="goToQuestion(index)"
            >
              {{ index + 1 }}
            </div>
          </div>
        </el-card>

        <!-- 题目展示 -->
        <div class="question-container">
          <div
            v-for="(examQuestion, index) in exam.examQuestions"
            :key="examQuestion.id"
            :ref="el => questionRefs[index] = el"
            class="question-item"
          >
            <el-card>
              <div class="question-header">
                <span class="question-number">第 {{ index + 1 }} 题</span>
                <el-tag size="small">{{ getQuestionTypeText(examQuestion.question.type) }}</el-tag>
                <span class="question-score">{{ examQuestion.score }} 分</span>
              </div>

              <div class="question-content">
                {{ examQuestion.question.content }}
              </div>

              <!-- 单选题 -->
              <el-radio-group
                v-if="examQuestion.question.type === 'SINGLE_CHOICE'"
                v-model="answers[index]"
                @change="saveAnswers"
                class="option-group"
              >
                <el-radio
                  v-for="(option, key) in parseOptions(examQuestion.question.options)"
                  :key="key"
                  :label="key"
                  class="option-item"
                >
                  <span class="option-label">{{ key }}.</span>
                  <span class="option-text">{{ option }}</span>
                </el-radio>
              </el-radio-group>

              <!-- 多选题 -->
              <el-checkbox-group
                v-else-if="examQuestion.question.type === 'MULTIPLE_CHOICE'"
                v-model="answers[index]"
                @change="saveAnswers"
                class="option-group"
              >
                <el-checkbox
                  v-for="(option, key) in parseOptions(examQuestion.question.options)"
                  :key="key"
                  :label="key"
                  class="option-item"
                >
                  <span class="option-label">{{ key }}.</span>
                  <span class="option-text">{{ option }}</span>
                </el-checkbox>
              </el-checkbox-group>

              <!-- 判断题 -->
              <el-radio-group
                v-else-if="examQuestion.question.type === 'TRUE_FALSE'"
                v-model="answers[index]"
                @change="saveAnswers"
                class="option-group"
              >
                <el-radio
                  v-for="(option, key) in parseOptions(examQuestion.question.options)"
                  :key="key"
                  :label="key"
                  class="option-item"
                >
                  <span class="option-label">{{ key }}.</span>
                  <span class="option-text">{{ option }}</span>
                </el-radio>
              </el-radio-group>

              <!-- 填空题 -->
              <el-input
                v-else-if="examQuestion.question.type === 'FILL_BLANK'"
                v-model="answers[index]"
                type="textarea"
                :rows="3"
                placeholder="请输入答案"
                @blur="saveAnswers"
              />

              <!-- 简答题 -->
              <el-input
                v-else-if="examQuestion.question.type === 'SHORT_ANSWER'"
                v-model="answers[index]"
                type="textarea"
                :rows="6"
                placeholder="请输入答案"
                @blur="saveAnswers"
              />
            </el-card>
          </div>
        </div>

        <!-- 提交按钮 -->
        <div class="submit-container">
          <el-button type="primary" size="large" @click="handleSubmit" :loading="submitting">
            提交试卷
          </el-button>
        </div>
      </div>

      <!-- 提交成功提示 -->
      <el-result
        v-else-if="submitted"
        icon="success"
        title="提交成功！"
      >
        <template #sub-title>
          <div style="margin-top: 20px;">
            <el-alert
              title="答题完成"
              type="success"
              :closable="false"
              style="margin-bottom: 20px;"
            >
              <p style="font-size: 15px; margin-bottom: 10px;">
                ✅ 您的答案已成功提交
              </p>
              <p style="font-size: 15px; margin-bottom: 10px;">
                📊 客观题已自动评分
              </p>
              <p style="font-size: 15px; margin-bottom: 10px;">
                📝 主观题由教师批改后更新分数
              </p>
              <p style="font-size: 14px; color: #909399; margin-top: 15px;">
                请在考试详情页查看成绩
              </p>
            </el-alert>
          </div>
        </template>
        <template #extra>
          <el-space>
            <el-button type="primary" @click="handleBackToDetail">查看考试详情</el-button>
            <el-button @click="handleBack">返回考试列表</el-button>
          </el-space>
        </template>
      </el-result>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Clock } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const submitted = ref(false)
const exam = ref(null)
const answers = ref([])
const questionRefs = ref([])
const currentQuestionIndex = ref(0)
const timeRemaining = ref(0)
let timer = null
let startTime = null

const examId = route.params.id

const formatTimeRemaining = computed(() => {
  const hours = Math.floor(timeRemaining.value / 3600)
  const minutes = Math.floor((timeRemaining.value % 3600) / 60)
  const seconds = timeRemaining.value % 60
  
  if (hours > 0) {
    return `${hours}:${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
  }
  return `${minutes}:${String(seconds).padStart(2, '0')}`
})

const loadExam = async () => {
  loading.value = true
  try {
    const response = await api.get(`/exams/${examId}`)
    if (response.data.code === 200) {
      exam.value = response.data.data
      
      // 检查考试是否可以参加
      const now = new Date()
      const start = new Date(exam.value.startTime)
      const end = new Date(exam.value.endTime)
      
      if (now < start) {
        ElMessage.warning('考试还未开始')
        router.back()
        return
      }
      
      if (now > end) {
        ElMessage.warning('考试已结束')
        router.back()
        return
      }
      
      // 初始化答案数组，多选题需要数组
      answers.value = exam.value.examQuestions.map(eq => {
        // 多选题初始化为空数组
        if (eq.question.type === 'MULTIPLE_CHOICE') {
          return []
        }
        return null
      })
      
      // 从localStorage恢复答案
      const savedAnswers = localStorage.getItem(`exam_${examId}_answers`)
      if (savedAnswers) {
        try {
          answers.value = JSON.parse(savedAnswers)
        } catch (e) {
          console.error('恢复答案失败:', e)
        }
      }
      
      // 计算剩余时间
      startTime = localStorage.getItem(`exam_${examId}_startTime`)
      if (!startTime) {
        startTime = Date.now()
        localStorage.setItem(`exam_${examId}_startTime`, startTime)
      } else {
        startTime = parseInt(startTime)
      }
      
      const elapsedSeconds = Math.floor((Date.now() - startTime) / 1000)
      const totalSeconds = exam.value.duration * 60
      timeRemaining.value = Math.max(0, totalSeconds - elapsedSeconds)
      
      // 启动计时器
      startTimer()
    }
  } catch (error) {
    console.error('加载考试失败:', error)
    ElMessage.error('加载失败')
    router.back()
  } finally {
    loading.value = false
  }
}

const startTimer = () => {
  timer = setInterval(() => {
    timeRemaining.value--
    
    if (timeRemaining.value <= 0) {
      clearInterval(timer)
      ElMessage.warning('考试时间到，自动提交')
      handleSubmit()
    }
  }, 1000)
}

const saveAnswers = () => {
  localStorage.setItem(`exam_${examId}_answers`, JSON.stringify(answers.value))
}

const hasAnswer = (index) => {
  const answer = answers.value[index]
  if (Array.isArray(answer)) {
    return answer.length > 0
  }
  return answer !== null && answer !== undefined && answer !== ''
}

const goToQuestion = (index) => {
  currentQuestionIndex.value = index
  questionRefs.value[index]?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const parseOptions = (optionsJson) => {
  if (!optionsJson) return {}
  try {
    return JSON.parse(optionsJson)
  } catch (e) {
    return {}
  }
}

const getQuestionTypeText = (type) => {
  const map = {
    SINGLE_CHOICE: '单选题',
    MULTIPLE_CHOICE: '多选题',
    TRUE_FALSE: '判断题',
    FILL_BLANK: '填空题',
    SHORT_ANSWER: '简答题'
  }
  return map[type] || type
}

const calculateScore = () => {
  let totalScore = 0
  let obtainedScore = 0

  exam.value.examQuestions.forEach((examQuestion, index) => {
    totalScore += examQuestion.score
    const studentAnswer = answers.value[index]
    const correctAnswer = examQuestion.question.answer

    // 自动评分（仅客观题：单选、多选、判断）
    if (examQuestion.question.type === 'SINGLE_CHOICE' || 
        examQuestion.question.type === 'TRUE_FALSE') {
      if (studentAnswer === correctAnswer) {
        obtainedScore += examQuestion.score
      }
    } else if (examQuestion.question.type === 'MULTIPLE_CHOICE') {
      // 多选题：完全正确才得分
      const studentAnswerSorted = Array.isArray(studentAnswer) 
        ? studentAnswer.sort().join(',') 
        : ''
      const correctAnswerSorted = correctAnswer.split(',').sort().join(',')
      
      if (studentAnswerSorted === correctAnswerSorted) {
        obtainedScore += examQuestion.score
      }
    }
    // 主观题（填空题、简答题）不自动评分，需要教师手动批改
  })

  return { totalScore, obtainedScore }
}

const handleSubmit = async () => {
  // 检查是否所有题目都已作答
  const unansweredCount = answers.value.filter((a, index) => !hasAnswer(index)).length
  
  if (unansweredCount > 0) {
    try {
      await ElMessageBox.confirm(
        `还有 ${unansweredCount} 道题未作答，确定要提交吗？`,
        '提示',
        {
          confirmButtonText: '确定提交',
          cancelButtonText: '继续答题',
          type: 'warning'
        }
      )
    } catch {
      return
    }
  } else {
    try {
      await ElMessageBox.confirm('确定要提交试卷吗？提交后不可修改', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      return
    }
  }

  submitting.value = true
  try {
    const { totalScore, obtainedScore } = calculateScore()
    
    // 确保多选题答案格式正确
    const formattedAnswers = answers.value.map((answer, index) => {
      const questionType = exam.value.examQuestions[index].question.type
      if (questionType === 'MULTIPLE_CHOICE') {
        // 多选题确保是数组
        return Array.isArray(answer) ? answer : []
      }
      return answer
    })
    
    const resultData = {
      student: { id: userStore.user.id },
      totalScore: totalScore,
      obtainedScore: obtainedScore,
      answers: JSON.stringify(formattedAnswers)
    }

    console.log('提交数据:', resultData)

    const response = await api.post(`/exams/${examId}/submit`, resultData)
    if (response.data.code === 200) {
      submitted.value = true
      // 清除本地保存的答案
      localStorage.removeItem(`exam_${examId}_answers`)
      localStorage.removeItem(`exam_${examId}_startTime`)
      clearInterval(timer)
      ElMessage.success('提交成功')
    } else {
      ElMessage.error(response.data.message || '提交失败')
    }
  } catch (error) {
    console.error('提交失败:', error)
    ElMessage.error('提交失败: ' + (error.response?.data?.message || error.message))
  } finally {
    submitting.value = false
  }
}

const handleBack = () => {
  router.push('/exams')
}

const handleBackToDetail = () => {
  router.push(`/exams/${examId}`)
}

onMounted(() => {
  loadExam()
})

onBeforeUnmount(() => {
  if (timer) {
    clearInterval(timer)
  }
})
</script>

<style scoped>
.exam-take {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.timer {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 16px;
  font-weight: bold;
  color: #409eff;
}

.time-warning {
  color: #f56c6c !important;
  animation: blink 1s infinite;
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0.5; }
}

.answer-card {
  margin-bottom: 20px;
  background-color: #f5f7fa;
}

.answer-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(40px, 1fr));
  gap: 10px;
}

.answer-item {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  cursor: pointer;
  background-color: white;
  transition: all 0.3s;
}

.answer-item:hover {
  border-color: #409eff;
  color: #409eff;
}

.answer-item.answered {
  background-color: #409eff;
  color: white;
  border-color: #409eff;
}

.answer-item.current {
  border: 2px solid #f56c6c;
  font-weight: bold;
}

.question-container {
  margin-top: 20px;
}

.question-item {
  margin-bottom: 20px;
}

.question-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
  padding-bottom: 10px;
  border-bottom: 1px solid #eee;
}

.question-number {
  font-size: 16px;
  font-weight: bold;
}

.question-score {
  margin-left: auto;
  color: #f56c6c;
  font-weight: bold;
}

.question-content {
  font-size: 15px;
  line-height: 1.8;
  margin-bottom: 20px;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.option-group {
  width: 100%;
}

.option-item {
  display: flex !important;
  align-items: flex-start;
  margin: 15px 0 !important;
  padding: 12px;
  border-radius: 6px;
  background-color: #f9fafb;
  transition: background-color 0.2s;
}

.option-item:hover {
  background-color: #ecf5ff;
}

.option-label {
  display: inline-block;
  min-width: 30px;
  font-weight: 600;
  color: #606266;
  margin-right: 8px;
}

.option-text {
  flex: 1;
  word-wrap: break-word;
  word-break: break-word;
  line-height: 1.6;
  color: #303133;
}

.submit-container {
  text-align: center;
  margin-top: 30px;
  padding: 20px 0;
}
</style>
