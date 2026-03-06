<template>
  <div class="exam-grade">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <el-button link @click="handleBack">
            <el-icon><ArrowLeft /></el-icon>
            返回成绩列表
          </el-button>
          <span>{{ isGraded ? '查看答卷' : '批改试卷' }}</span>
        </div>
      </template>

      <div v-if="exam && result">
        <!-- 学生信息和分数统计 -->
        <el-card shadow="never" style="margin-bottom: 20px;">
          <el-descriptions :column="4" border>
            <el-descriptions-item label="学号">
              {{ result.student?.username }}
            </el-descriptions-item>
            <el-descriptions-item label="姓名">
              {{ result.student?.realName || result.student?.username }}
            </el-descriptions-item>
            <el-descriptions-item label="得分">
              <el-tag type="primary" size="large">
                {{ result.obtainedScore }} / {{ result.totalScore }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="得分率">
              <el-tag :type="getScoreRateType(result.obtainedScore, result.totalScore)" size="large">
                {{ ((result.obtainedScore / result.totalScore) * 100).toFixed(1) }}%
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 题目分页展示 -->
        <div class="questions-container">
          <div
            v-for="(examQuestion, index) in paginatedQuestions"
            :key="examQuestion.id"
            class="question-item"
          >
            <el-card>
              <div class="question-header">
                <span class="question-number">第 {{ getQuestionNumber(index) }} 题</span>
                <el-tag size="small">{{ getQuestionTypeText(examQuestion.question.type) }}</el-tag>
                <span class="question-score">{{ examQuestion.score }} 分</span>
                <!-- 客观题显示正确/错误标签 -->
                <el-tag
                  v-if="examQuestion.question.type !== 'SHORT_ANSWER' && examQuestion.question.type !== 'FILL_BLANK'"
                  :type="isAnswerCorrect(getQuestionNumber(index) - 1, examQuestion) ? 'success' : 'danger'"
                  size="small"
                >
                  {{ isAnswerCorrect(getQuestionNumber(index) - 1, examQuestion) ? '正确' : '错误' }}
                </el-tag>
              </div>

              <div class="question-content">
                {{ examQuestion.question.content }}
              </div>

              <div class="answer-section">
                <div class="student-answer">
                  <strong>学生答案：</strong>
                  <span>{{ formatAnswer(getStudentAnswer(getQuestionNumber(index) - 1), examQuestion.question) }}</span>
                </div>
                
                <!-- 客观题显示正确答案 -->
                <div v-if="examQuestion.question.type !== 'SHORT_ANSWER' && examQuestion.question.type !== 'FILL_BLANK'" class="correct-answer">
                  <strong>正确答案：</strong>
                  <span style="color: #67c23a;">{{ formatAnswer(examQuestion.question.answer, examQuestion.question) }}</span>
                </div>
                
                <!-- 主观题评分 -->
                <div v-if="examQuestion.question.type === 'SHORT_ANSWER' || examQuestion.question.type === 'FILL_BLANK'" class="subjective-score">
                  <strong>得分：</strong>
                  <el-input-number
                    v-model="subjectiveScores[getQuestionNumber(index) - 1]"
                    :min="0"
                    :max="examQuestion.score"
                    :precision="0"
                    :disabled="isGraded"
                    size="small"
                    style="width: 120px;"
                  />
                  <span style="margin-left: 10px; color: #909399;">/ {{ examQuestion.score }} 分</span>
                  <el-tag v-if="isGraded" type="success" size="small" style="margin-left: 10px;">
                    已批改
                  </el-tag>
                </div>
                
                <div v-if="examQuestion.question.explanation" class="explanation">
                  <strong>答案解析：</strong>
                  <span>{{ examQuestion.question.explanation }}</span>
                </div>
              </div>
            </el-card>
          </div>
        </div>

        <!-- 分页控件 -->
        <div class="pagination-container">
          <el-pagination
            v-model:current-page="currentPage"
            :page-size="pageSize"
            :total="exam.examQuestions.length"
            layout="prev, pager, next, jumper, total"
            @current-change="handlePageChange"
          />
        </div>

        <!-- 操作按钮 -->
        <div v-if="!isGraded" class="action-buttons">
          <el-button type="primary" size="large" @click="handleSaveGrade" :loading="saving">
            保存批改并返回
          </el-button>
          <el-button size="large" @click="handleBack">
            取消
          </el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const saving = ref(false)
const exam = ref(null)
const result = ref(null)
const subjectiveScores = ref({})
const currentPage = ref(1)
const pageSize = 5 // 每页显示5道题

const examId = route.params.examId
const resultId = route.params.resultId

const isGraded = computed(() => result.value?.graded === true)

const paginatedQuestions = computed(() => {
  if (!exam.value?.examQuestions) return []
  const start = (currentPage.value - 1) * pageSize
  const end = start + pageSize
  return exam.value.examQuestions.slice(start, end)
})

const getQuestionNumber = (index) => {
  return (currentPage.value - 1) * pageSize + index + 1
}

const loadExam = async () => {
  try {
    const response = await api.get(`/exams/${examId}`)
    if (response.data.code === 200) {
      exam.value = response.data.data
    }
  } catch (error) {
    console.error('加载考试信息失败:', error)
  }
}

const loadResult = async () => {
  loading.value = true
  try {
    const response = await api.get(`/exams/${examId}/results`)
    if (response.data.code === 200) {
      const results = response.data.data || []
      result.value = results.find(r => r.id == resultId)
      
      if (!result.value) {
        ElMessage.error('未找到考试结果')
        handleBack()
        return
      }
      
      // 初始化主观题得分
      subjectiveScores.value = {}
      if (result.value.subjectiveScores) {
        try {
          subjectiveScores.value = JSON.parse(result.value.subjectiveScores)
        } catch (e) {
          console.error('解析主观题得分失败:', e)
        }
      }
      
      // 如果没有批改过，初始化为0
      exam.value.examQuestions.forEach((eq, index) => {
        if (eq.question.type === 'SHORT_ANSWER' || eq.question.type === 'FILL_BLANK') {
          if (subjectiveScores.value[index] === undefined) {
            subjectiveScores.value[index] = 0
          }
        }
      })
    }
  } catch (error) {
    console.error('加载考试结果失败:', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

const getStudentAnswer = (index) => {
  if (!result.value?.answers) return null
  try {
    const answers = JSON.parse(result.value.answers)
    return answers[index]
  } catch (e) {
    return null
  }
}

const isAnswerCorrect = (index, examQuestion) => {
  const studentAnswer = getStudentAnswer(index)
  const correctAnswer = examQuestion.question.answer
  const questionType = examQuestion.question.type

  if (questionType === 'SINGLE_CHOICE' || questionType === 'TRUE_FALSE') {
    return studentAnswer === correctAnswer
  } else if (questionType === 'MULTIPLE_CHOICE') {
    const studentAnswerSorted = Array.isArray(studentAnswer) 
      ? studentAnswer.sort().join(',') 
      : ''
    const correctAnswerSorted = correctAnswer.split(',').sort().join(',')
    return studentAnswerSorted === correctAnswerSorted
  }
  
  return false
}

const formatAnswer = (answer, question) => {
  if (!answer) return '未作答'
  
  if (question.type === 'MULTIPLE_CHOICE' && Array.isArray(answer)) {
    return answer.join(', ')
  }
  
  return answer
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

const getScoreRateType = (obtained, total) => {
  const rate = (obtained / total) * 100
  if (rate >= 90) return 'success'
  if (rate >= 60) return 'warning'
  return 'danger'
}

const handlePageChange = (page) => {
  currentPage.value = page
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const handleSaveGrade = async () => {
  if (isGraded.value) {
    ElMessage.warning('该试卷已完成批改')
    return
  }
  
  saving.value = true
  try {
    const gradeData = {
      subjectiveScores: JSON.stringify(subjectiveScores.value)
    }
    
    const response = await api.put(`/exams/results/${resultId}/grade`, gradeData)
    if (response.data.code === 200) {
      ElMessage.success('批改成功')
      handleBack()
    } else {
      ElMessage.error(response.data.message || '批改失败')
    }
  } catch (error) {
    console.error('批改失败:', error)
    ElMessage.error('批改失败: ' + (error.response?.data?.message || error.message))
  } finally {
    saving.value = false
  }
}

const handleBack = () => {
  router.push(`/exams/${examId}/results`)
}

onMounted(async () => {
  await loadExam()
  await loadResult()
})
</script>

<style scoped>
.exam-grade {
  padding: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.questions-container {
  margin: 20px 0;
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
  margin-bottom: 15px;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.answer-section {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.student-answer,
.correct-answer,
.explanation,
.subjective-score {
  padding: 15px;
  border-radius: 6px;
  background-color: #f5f7fa;
  line-height: 1.8;
}

.student-answer strong,
.correct-answer strong,
.explanation strong,
.subjective-score strong {
  display: inline-block;
  margin-bottom: 8px;
  color: #606266;
}

.student-answer span,
.correct-answer span,
.explanation span {
  display: block;
  margin-top: 5px;
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin: 30px 0;
}

.action-buttons {
  text-align: center;
  margin-top: 30px;
  padding: 20px 0;
  border-top: 1px solid #eee;
}
</style>
