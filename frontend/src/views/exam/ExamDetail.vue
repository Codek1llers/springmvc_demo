<template>
  <div class="exam-detail">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <el-button 
            size="small"
            :icon="ArrowLeft"
            @click="handleBack"
            class="back-btn"
          >
            返回
          </el-button>
          <span>考试详情</span>
        </div>
      </template>

      <div v-if="exam">
        <!-- 考试基本信息 -->
        <el-descriptions :column="2" border>
          <el-descriptions-item label="考试名称">{{ exam.name }}</el-descriptions-item>
          <el-descriptions-item label="课程名称">{{ exam.course?.name }}</el-descriptions-item>
          <el-descriptions-item label="班级名称">{{ exam.classEntity?.name }}</el-descriptions-item>
          <el-descriptions-item label="考试时长">{{ exam.duration }} 分钟</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ formatTime(exam.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatTime(exam.endTime) }}</el-descriptions-item>
          <el-descriptions-item label="考试状态">
            <el-tag :type="getStatusType(exam.status)">
              {{ getStatusText(exam.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="题目数量">{{ exam.examQuestions?.length || 0 }} 题</el-descriptions-item>
        </el-descriptions>

        <!-- 操作按钮 -->
        <div style="margin-top: 20px;">
          <el-button
            v-if="userStore.isStudent() && canTakeExam"
            type="primary"
            @click="handleTakeExam"
            :disabled="!isExamInProgress"
          >
            {{ isExamInProgress ? '开始考试' : '考试未开始或已结束' }}
          </el-button>
          <el-button
            v-if="userStore.isTeacher()"
            type="success"
            @click="handleViewResults"
          >
            查看结果统计
          </el-button>
        </div>

        <!-- 学生已提交提示 -->
        <el-alert
          v-if="userStore.isStudent() && !canTakeExam"
          title="您已提交试卷"
          type="success"
          :closable="false"
          style="margin-top: 20px;"
        >
          <template v-if="myResult">
            <p style="font-size: 15px; margin-bottom: 8px;">
              <strong>提交时间：</strong>{{ formatTime(myResult.createTime) }}
            </p>
            <p style="font-size: 15px; margin-bottom: 8px;">
              <strong>得分：</strong>
              <span style="color: #67c23a; font-size: 20px; font-weight: bold;">
                {{ myResult.obtainedScore }}
              </span>
              <span style="color: #909399;"> / {{ myResult.totalScore }}</span>
            </p>
            <p style="font-size: 13px; color: #909399; margin-top: 12px;">
              📄 客观题已自动评分，主观题由教师批改后更新分数
            </p>
          </template>
        </el-alert>

        <!-- 题目列表（仅教师可见） -->
        <div v-if="userStore.isTeacher()">
          <el-divider content-position="left">考试题目</el-divider>
          <el-table :data="exam.examQuestions" style="width: 100%">
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="question.content" label="题目内容" show-overflow-tooltip />
            <el-table-column prop="question.type" label="题型" width="100">
              <template #default="scope">
                {{ getQuestionTypeText(scope.row.question?.type) }}
              </template>
            </el-table-column>
            <el-table-column prop="score" label="分值" width="80" />
            <el-table-column prop="question.difficulty" label="难度" width="100">
              <template #default="scope">
                <el-tag :type="getDifficultyType(scope.row.question?.difficulty)" size="small">
                  {{ getDifficultyText(scope.row.question?.difficulty) }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 学生提示信息 -->
        <div v-else>
          <el-divider content-position="left">考试说明</el-divider>
          <el-alert
            :title="isExamInProgress ? '考试进行中' : '考试信息'"
            :type="isExamInProgress ? 'success' : 'info'"
            :closable="false"
            style="margin-bottom: 20px;"
          >
            <p style="font-size: 15px; margin-bottom: 10px;">• 本次考试共 <strong>{{ exam.examQuestions?.length || 0 }}</strong> 道题目</p>
            <p style="font-size: 15px; margin-bottom: 10px;">• 考试时长：<strong>{{ exam.duration }}</strong> 分钟</p>
            <p style="font-size: 15px; margin-bottom: 10px;">• 开始时间：{{ formatTime(exam.startTime) }}</p>
            <p style="font-size: 15px; margin-bottom: 10px;">• 结束时间：{{ formatTime(exam.endTime) }}</p>
            <p v-if="!isExamInProgress" style="color: #f56c6c; font-weight: bold; font-size: 15px; margin-top: 15px;">
              ⚠️ 考试未开始或已结束，具体题目将在考试开始后显示
            </p>
            <p v-else style="color: #67c23a; font-weight: bold; font-size: 15px; margin-top: 15px;">
              ✅ 考试正在进行中，点击上方“开始考试”按钮进入答题页面
            </p>
          </el-alert>
          
          <!-- 考试须知 -->
          <el-card shadow="never" style="background-color: #f5f7fa;">
            <template #header>
              <strong>考试须知</strong>
            </template>
            <div style="line-height: 2;">
              <p>1. 请提前准备好答题环境，确保网络稳定</p>
              <p>2. 考试开始后无法暂停，请合理安排时间</p>
              <p>3. 答案会自动保存，但请尽量避免关闭浏览器</p>
              <p>4. 考试时间到后将自动提交试卷</p>
              <p>5. 提交后不可修改，请仔细检查后再提交</p>
            </div>
          </el-card>
        </div>

        <!-- 参与学生统计（教师可见） -->
        <div v-if="userStore.isTeacher()" style="margin-top: 30px;">
          <el-divider content-position="left">参与情况</el-divider>
          <el-row :gutter="20">
            <el-col :span="6">
              <el-statistic title="班级人数" :value="classStudentCount" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="已提交" :value="submittedCount" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="未提交" :value="classStudentCount - submittedCount" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="提交率" :value="submitRate" suffix="%" />
            </el-col>
          </el-row>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const exam = ref(null)
const results = ref([])
const classStudentCount = ref(0)

const examId = route.params.id

const submittedCount = computed(() => results.value.length)
const submitRate = computed(() => {
  if (classStudentCount.value === 0) return 0
  return Math.round((submittedCount.value / classStudentCount.value) * 100)
})

const isExamInProgress = computed(() => {
  if (!exam.value) return false
  const now = new Date()
  const start = new Date(exam.value.startTime)
  const end = new Date(exam.value.endTime)
  return now >= start && now <= end
})

const canTakeExam = computed(() => {
  // 检查学生是否已提交
  if (!userStore.user) return false
  const userId = userStore.user.id
  return !results.value.some(r => r.student?.id === userId)
})

const myResult = computed(() => {
  if (!userStore.user) return null
  const userId = userStore.user.id
  return results.value.find(r => r.student?.id === userId)
})

const loadExam = async () => {
  loading.value = true
  try {
    const response = await api.get(`/exams/${examId}`)
    if (response.data.code === 200) {
      exam.value = response.data.data
      
      // 前端动态计算考试状态
      if (exam.value) {
        const now = new Date()
        const start = new Date(exam.value.startTime)
        const end = new Date(exam.value.endTime)
        
        if (now < start) {
          exam.value.status = 'NOT_STARTED'
        } else if (now >= start && now <= end) {
          exam.value.status = 'IN_PROGRESS'
        } else {
          exam.value.status = 'ENDED'
        }
      }
      
      // 加载考试结果
      await loadResults()
      
      // 加载班级学生数
      if (exam.value.classEntity?.id) {
        await loadClassStudentCount()
      }
    } else {
      ElMessage.error('加载失败')
    }
  } catch (error) {
    console.error('加载考试详情失败:', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

const loadResults = async () => {
  try {
    const response = await api.get(`/exams/${examId}/results`)
    if (response.data.code === 200) {
      results.value = response.data.data || []
    }
  } catch (error) {
    console.error('加载考试结果失败:', error)
  }
}

const loadClassStudentCount = async () => {
  try {
    const response = await api.get(`/classes/${exam.value.classEntity.id}`)
    if (response.data.code === 200) {
      const classData = response.data.data
      classStudentCount.value = classData.students?.length || 0
    }
  } catch (error) {
    console.error('加载班级信息失败:', error)
  }
}

const handleTakeExam = () => {
  router.push(`/exams/${examId}/take`)
}

const handleViewResults = () => {
  router.push(`/exams/${examId}/results`)
}

const handleBack = () => {
  router.back()
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const getStatusType = (status) => {
  const map = {
    NOT_STARTED: 'info',
    IN_PROGRESS: 'success',
    ENDED: 'warning'
  }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = {
    NOT_STARTED: '未开始',
    IN_PROGRESS: '进行中',
    ENDED: '已结束'
  }
  return map[status] || status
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

const getDifficultyText = (difficulty) => {
  const map = {
    EASY: '简单',
    MEDIUM: '中等',
    HARD: '困难'
  }
  return map[difficulty] || difficulty
}

const getDifficultyType = (difficulty) => {
  const map = {
    EASY: 'success',
    MEDIUM: 'warning',
    HARD: 'danger'
  }
  return map[difficulty] || 'info'
}

onMounted(() => {
  loadExam()
})
</script>

<style scoped>
.exam-detail {
  padding: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 返回按钮样式 */
.back-btn {
  color: #2d8659;
  border-color: #2d8659;
  background: #f0f9f5;
  border: 1px solid #2d8659;
  font-size: 13px;
  padding: 6px 12px;
  transition: all 0.3s ease;
}

.back-btn:hover {
  background: #2d8659;
  color: #ffffff;
  border-color: #2d8659;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(45, 134, 89, 0.3);
}
</style>
