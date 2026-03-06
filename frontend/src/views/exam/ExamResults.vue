<template>
  <div class="exam-results">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <el-button link @click="handleBack">
            <el-icon><ArrowLeft /></el-icon>
            返回
          </el-button>
          <span>考试结果统计</span>
        </div>
      </template>

      <div v-if="exam">
        <!-- 考试基本信息 -->
        <el-descriptions :column="3" border style="margin-bottom: 20px;">
          <el-descriptions-item label="考试名称">{{ exam.name }}</el-descriptions-item>
          <el-descriptions-item label="课程">{{ exam.course?.name }}</el-descriptions-item>
          <el-descriptions-item label="班级">{{ exam.classEntity?.name }}</el-descriptions-item>
        </el-descriptions>

        <!-- 统计数据 -->
        <el-row :gutter="20" style="margin-bottom: 30px;">
          <el-col :span="6">
            <el-statistic title="参与人数" :value="results.length" suffix="人" />
          </el-col>
          <el-col :span="6">
            <el-statistic title="平均分" :value="averageScore" :precision="1" />
          </el-col>
          <el-col :span="6">
            <el-statistic title="最高分" :value="maxScore" />
          </el-col>
          <el-col :span="6">
            <el-statistic title="最低分" :value="minScore" />
          </el-col>
        </el-row>

        <!-- 成绩分布图表 -->
        <el-row :gutter="20" style="margin-bottom: 30px;">
          <el-col :span="12">
            <el-card shadow="never">
              <template #header>成绩分布</template>
              <v-chart :option="scoreDistributionOption" style="height: 350px;" />
            </el-card>
          </el-col>
          <el-col :span="12">
            <el-card shadow="never">
              <template #header>分数段统计</template>
              <v-chart :option="scoreRangeOption" style="height: 350px;" />
            </el-card>
          </el-col>
        </el-row>

        <!-- 成绩列表 -->
        <el-card shadow="never">
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <span>成绩明细</span>
              <el-button type="primary" @click="handleExport">导出成绩单</el-button>
            </div>
          </template>
          
          <el-table :data="results" style="width: 100%">
            <el-table-column type="index" label="排名" width="60" />
            <el-table-column prop="student.username" label="学号" width="120" />
            <el-table-column label="姓名" width="120">
              <template #default="scope">
                {{ scope.row.student?.realName || scope.row.student?.username || '未知' }}
              </template>
            </el-table-column>
            <el-table-column prop="obtainedScore" label="得分" width="100" sortable>
              <template #default="scope">
                <el-tag :type="getScoreType(scope.row.obtainedScore, scope.row.totalScore)">
                  {{ scope.row.obtainedScore }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="totalScore" label="总分" width="100" />
            <el-table-column label="得分率" width="120">
              <template #default="scope">
                {{ ((scope.row.obtainedScore / scope.row.totalScore) * 100).toFixed(1) }}%
              </template>
            </el-table-column>
            <el-table-column prop="submitTime" label="提交时间" width="180">
              <template #default="scope">
                {{ formatTime(scope.row.submitTime) }}
              </template>
            </el-table-column>
            <el-table-column label="批改状态" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.graded ? 'success' : 'warning'" size="small">
                  {{ scope.row.graded ? '已批改' : '待批改' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="scope">
                <el-button 
                  v-if="!scope.row.graded"
                  type="primary" 
                  size="small" 
                  @click="handleGrade(scope.row)"
                >
                  开始批改
                </el-button>
                <el-button 
                  v-else
                  type="info" 
                  size="small" 
                  plain
                  @click="handleGrade(scope.row)"
                >
                  查看详情
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>
    </el-card>

    <!-- 答卷查看对话框 -->
   <el-dialog
      v-model="answerDialogVisible"
      :title="`${currentResult?.student?.realName || currentResult?.student?.username || 'undefined'} 的答卷`"
      width="70%"
      @close="currentResult = null"
    >
      <div v-if="currentResult && exam">
        <div class="result-header">
          <el-descriptions :column="3" size="small" border>
            <el-descriptions-item label="得分">
              {{ currentResult.obtainedScore }} / {{ currentResult.totalScore }}
            </el-descriptions-item>
            <el-descriptions-item label="得分率">
              {{ ((currentResult.obtainedScore / currentResult.totalScore) * 100).toFixed(1) }}%
            </el-descriptions-item>
            <el-descriptions-item label="提交时间">
              {{ formatTime(currentResult.submitTime) }}
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="answer-list">
          <div
            v-for="(examQuestion, index) in exam.examQuestions"
            :key="examQuestion.id"
            class="answer-item"
          >
            <el-card shadow="never">
              <div class="question-header">
                <span class="question-number">第 {{ index + 1 }} 题</span>
                <el-tag size="small">{{ getQuestionTypeText(examQuestion.question.type) }}</el-tag>
                <span class="question-score">{{ examQuestion.score }} 分</span>
                <!-- 主观题(简答题)不显示正确/错误标签 -->
                <el-tag
                  v-if="examQuestion.question.type !== 'SHORT_ANSWER' && examQuestion.question.type !== 'FILL_BLANK'"
                  :type="isAnswerCorrect(index, examQuestion) ? 'success' : 'danger'"
                  size="small"
                >
                  {{ isAnswerCorrect(index, examQuestion) ? '正确' : '错误' }}
                </el-tag>
              </div>

              <div class="question-content">
                {{ examQuestion.question.content }}
              </div>

              <div class="answer-section">
                <div class="student-answer">
                  <strong>学生答案：</strong>
                  <span>{{ formatAnswer(getStudentAnswer(index), examQuestion.question) }}</span>
                </div>
                <!-- 主观题(简答题、填空题)不显示正确答案 -->
                <div v-if="examQuestion.question.type !== 'SHORT_ANSWER' && examQuestion.question.type !== 'FILL_BLANK'" class="correct-answer">
                  <strong>正确答案：</strong>
                  <span style="color: #67c23a;">{{ formatAnswer(examQuestion.question.answer, examQuestion.question) }}</span>
                </div>
                <!-- 主观题评分 -->
                <div v-if="examQuestion.question.type === 'SHORT_ANSWER' || examQuestion.question.type === 'FILL_BLANK'" class="subjective-score">
                  <strong>得分：</strong>
                  <el-input-number
                    v-model="subjectiveScores[index]"
                    :min="0"
                    :max="examQuestion.score"
                    :precision="0"
                    :disabled="currentResult.graded"
                    size="small"
                    style="width: 120px;"
                  />
                  <span style="margin-left: 10px; color: #909399;">/ {{ examQuestion.score }} 分</span>
                  <el-tag v-if="currentResult.graded" type="success" size="small" style="margin-left: 10px;">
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
        
        <!-- 保存批改按钮 -->
        <div style="text-align: center; margin-top: 20px;">
          <el-button v-if="!currentResult.graded" type="primary" @click="handleSaveGrade" :loading="saving">
            保存批改
          </el-button>
          <el-button v-else type="primary" @click="handleRegrade" :loading="saving">
            重新批改
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import {
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent
} from 'echarts/components'
import VChart from 'vue-echarts'
import api from '@/api'

// 注册 ECharts 组件
use([
  CanvasRenderer,
  BarChart,
  LineChart,
  PieChart,
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent
])

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const saving = ref(false)
const exam = ref(null)
const results = ref([])
const answerDialogVisible = ref(false)
const currentResult = ref(null)
const subjectiveScores = ref({})

const examId = route.params.id

const averageScore = computed(() => {
  if (results.value.length === 0) return 0
  const sum = results.value.reduce((acc, r) => acc + r.obtainedScore, 0)
  return (sum / results.value.length).toFixed(1)
})

const maxScore = computed(() => {
  if (results.value.length === 0) return 0
  return Math.max(...results.value.map(r => r.obtainedScore))
})

const minScore = computed(() => {
  if (results.value.length === 0) return 0
  return Math.min(...results.value.map(r => r.obtainedScore))
})

// 成绩分布图表配置
const scoreDistributionOption = computed(() => {
  const scores = results.value.map(r => r.obtainedScore).sort((a, b) => a - b)
  
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    xAxis: {
      type: 'category',
      data: results.value.map((_, index) => `学生${index + 1}`)
    },
    yAxis: {
      type: 'value',
      name: '分数'
    },
    series: [
      {
        data: scores,
        type: 'bar',
        itemStyle: {
          color: '#409eff'
        },
        label: {
          show: true,
          position: 'top'
        }
      }
    ]
  }
})

// 分数段统计图表配置
const scoreRangeOption = computed(() => {
  const ranges = {
    '优秀(90-100)': 0,
    '良好(80-89)': 0,
    '中等(70-79)': 0,
    '及格(60-69)': 0,
    '不及格(0-59)': 0
  }

  results.value.forEach(r => {
    const score = r.obtainedScore
    const rate = (score / r.totalScore) * 100
    
    if (rate >= 90) ranges['优秀(90-100)']++
    else if (rate >= 80) ranges['良好(80-89)']++
    else if (rate >= 70) ranges['中等(70-79)']++
    else if (rate >= 60) ranges['及格(60-69)']++
    else ranges['不及格(0-59)']++
  })

  return {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}人 ({d}%)'
    },
    legend: {
      orient: 'horizontal',
      bottom: 0,
      left: 'center'
    },
    series: [
      {
        name: '分数段',
        type: 'pie',
        radius: ['40%', '65%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderRadius: 8,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}\n{d}%',
          fontSize: 12
        },
        labelLine: {
          show: true,
          length: 15,
          length2: 10
        },
        data: Object.entries(ranges).map(([name, value]) => ({ 
          name, 
          value,
          label: {
            show: value > 0
          }
        })),
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          },
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 'bold'
          }
        }
      }
    ]
  }
})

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

const loadResults = async () => {
  loading.value = true
  try {
    const response = await api.get(`/exams/${examId}/results`)
    if (response.data.code === 200) {
      results.value = response.data.data || []
      // 按得分降序排序
      results.value.sort((a, b) => b.obtainedScore - a.obtainedScore)
    }
  } catch (error) {
    console.error('加载考试结果失败:', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

const handleGrade = (result) => {
  router.push(`/exams/${examId}/results/${result.id}/grade`)
}

const handleViewAnswers = (result) => {
  currentResult.value = result
  answerDialogVisible.value = true
  
  // 初始化主观题得分
  subjectiveScores.value = {}
  if (result.subjectiveScores) {
    try {
      subjectiveScores.value = JSON.parse(result.subjectiveScores)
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

const getStudentAnswer = (index) => {
  if (!currentResult.value?.answers) return null
  try {
    const answers = JSON.parse(currentResult.value.answers)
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
  
  // 主观题无法自动判断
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

const getScoreType = (obtained, total) => {
  const rate = (obtained / total) * 100
  if (rate >= 90) return 'success'
  if (rate >= 60) return 'warning'
  return 'danger'
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN')
}

const handleExport = () => {
  // 简单的CSV导出
  let csv = '排名,学号,姓名,得分,总分,得分率,提交时间\n'
  
  results.value.forEach((result, index) => {
    const rate = ((result.obtainedScore / result.totalScore) * 100).toFixed(1)
    const studentName = result.student?.realName || result.student?.username || '未知'
    csv += `${index + 1},${result.student.username},${studentName},${result.obtainedScore},${result.totalScore},${rate}%,${formatTime(result.submitTime)}\n`
  })

  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `${exam.value.name}_成绩单.csv`
  link.click()
  
  ElMessage.success('导出成功')
}

const handleBack = () => {
  router.back()
}

const handleSaveGrade = async () => {
  saving.value = true
  try {
    const gradeData = {
      subjectiveScores: JSON.stringify(subjectiveScores.value)
    }
    
    const response = await api.put(`/exams/results/${currentResult.value.id}/grade`, gradeData)
    if (response.data.code === 200) {
      ElMessage.success('批改成功')
      answerDialogVisible.value = false
      // 重新加载结果
      await loadResults()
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

const handleRegrade = async () => {
  saving.value = true
  try {
    const gradeData = {
      subjectiveScores: JSON.stringify(subjectiveScores.value)
    }
    
    const response = await api.put(`/exams/results/${currentResult.value.id}/grade`, gradeData)
    if (response.data.code === 200) {
      ElMessage.success('重新批改成功')
      // 重新加载结果
      await loadResults()
    } else {
      ElMessage.error(response.data.message || '重新批改失败')
    }
  } catch (error) {
    console.error('重新批改失败:', error)
    ElMessage.error('重新批改失败: ' + (error.response?.data?.message || error.message))
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadExam()
  loadResults()
})
</script>

<style scoped>
.exam-results {
  padding: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.answer-list {
  margin-top: 20px;
}

.answer-item {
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

.result-header {
  margin-bottom: 20px;
}
</style>
