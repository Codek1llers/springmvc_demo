<template>
  <div class="dashboard-container">
    <!-- Welcome Section -->
    <div class="welcome-banner">
      <div class="welcome-content">
        <h1 class="welcome-title">欢迎回来，{{ userStore.user?.realName || userStore.user?.username }}</h1>
        <p class="welcome-subtitle">
          <el-tag :type="getRoleType(userStore.user?.role)" size="large" round effect="light">
            {{ getRoleText(userStore.user?.role) }}
          </el-tag>
        </p>
      </div>
    </div>

    <!-- Stats Cards -->
    <div v-loading="loading" class="stats-grid">
      <!-- Student View -->
      <template v-if="userStore.isStudent()">
        <div class="stat-card glass-card">
          <div class="stat-icon blue">
            <el-icon><School /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">我的班级</div>
            <div class="stat-value">{{ studentInfo.className || '未分配' }}</div>
            <div class="stat-subtitle">{{ studentInfo.major || '' }}</div>
          </div>
        </div>

        <div class="stat-card glass-card">
          <div class="stat-icon green">
            <el-icon><Reading /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">我的课程</div>
            <div class="stat-value">{{ stats.courseCount }}</div>
          </div>
        </div>

        <div class="stat-card glass-card">
          <div class="stat-icon orange">
            <el-icon><Document /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">待交作业</div>
            <div class="stat-value">{{ pendingAssignments.length }}</div>
          </div>
        </div>

        <div class="stat-card glass-card">
          <div class="stat-icon red">
            <el-icon><Edit /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">进行中考试</div>
            <div class="stat-value">{{ ongoingExams.length }}</div>
          </div>
        </div>
      </template>

      <!-- Teacher/Admin View -->
      <template v-else>
        <div class="stat-card glass-card">
          <div class="stat-icon blue">
            <el-icon><Reading /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">{{ userStore.isTeacher() ? '我的课程' : '课程总数' }}</div>
            <div class="stat-value">{{ stats.courseCount }}</div>
          </div>
        </div>

        <div class="stat-card glass-card">
          <div class="stat-icon green">
            <el-icon><School /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">{{ userStore.isTeacher() ? '我的班级' : '班级总数' }}</div>
            <div class="stat-value">{{ stats.classCount }}</div>
          </div>
        </div>

        <div class="stat-card glass-card">
          <div class="stat-icon orange">
            <el-icon><Document /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">{{ userStore.isTeacher() ? '我的作业' : '作业总数' }}</div>
            <div class="stat-value">{{ stats.assignmentCount }}</div>
          </div>
        </div>

        <div class="stat-card glass-card">
          <div class="stat-icon red">
            <el-icon><Edit /></el-icon>
          </div>
          <div class="stat-details">
            <div class="stat-label">{{ userStore.isTeacher() ? '我的考试' : '考试总数' }}</div>
            <div class="stat-value">{{ stats.examCount }}</div>
          </div>
        </div>
      </template>
    </div>

    <!-- Student Tasks -->
    <div v-if="userStore.isStudent()" class="tasks-section">
      <h2 class="section-title">📝 我的待办</h2>
      <el-row :gutter="24">
        <el-col :span="12">
          <div class="task-card glass-card">
            <h3 class="task-title">待提交作业</h3>
            <el-empty v-if="pendingAssignments.length === 0" description="暂无待提交作业" :image-size="100" />
            <div v-else class="task-list">
              <div 
                v-for="assignment in pendingAssignments.slice(0, 5)" 
                :key="assignment.id"
                class="task-item"
                @click="router.push(`/assignments/${assignment.id}/submit`)"
              >
                <div class="task-info">
                  <div class="task-name">{{ assignment.title }}</div>
                  <div class="task-meta">截止：{{ formatDateTime(assignment.deadline) }}</div>
                </div>
                <el-button type="primary" link>去提交 →</el-button>
              </div>
            </div>
          </div>
        </el-col>

        <el-col :span="12">
          <div class="task-card glass-card">
            <h3 class="task-title">进行中的考试</h3>
            <el-empty v-if="ongoingExams.length === 0" description="暂无进行中的考试" :image-size="100" />
            <div v-else class="task-list">
              <div 
                v-for="exam in ongoingExams.slice(0, 5)" 
                :key="exam.id"
                class="task-item"
                @click="router.push(`/exams/${exam.id}`)"
              >
                <div class="task-info">
                  <div class="task-name">{{ exam.name }}</div>
                  <div class="task-meta">结束：{{ formatDateTime(exam.endTime) }}</div>
                </div>
                <el-button type="success" link>去考试 →</el-button>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- Teacher Grading Tasks -->
    <div v-if="userStore.isTeacher()" class="tasks-section">
      <h2 class="section-title">📝 待批改作业</h2>
      <div class="task-card glass-card">
        <el-empty v-if="pendingGrades.length === 0" description="暂无待批改作业" :image-size="120" />
        <div v-else>
          <div class="task-list">
            <div 
              v-for="item in paginatedPendingGrades" 
              :key="item.submission.id"
              class="task-item"
              @click="router.push(`/assignments/${item.assignment.id}/grade/${item.submission.id}`)"
            >
              <div class="task-info">
                <div class="task-name">{{ item.assignment.title }}</div>
                <div class="task-meta">
                  学生:{{ item.submission.student?.realName || item.submission.student?.username }} · 
                  提交时间:{{ formatDateTime(item.submission.submitTime) }}
                </div>
              </div>
              <el-button type="success" size="default">去批改</el-button>
            </div>
          </div>
          <el-pagination
            v-if="pendingGrades.length > 0"
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50]"
            :total="pendingGrades.length"
            layout="total, sizes, prev, pager, next, jumper"
            style="margin-top: 20px; justify-content: center;"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { Reading, School, Document, Edit } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)

const stats = ref({
  courseCount: 0,
  classCount: 0,
  assignmentCount: 0,
  examCount: 0
})

const studentInfo = ref({
  className: '',
  major: ''
})

const pendingAssignments = ref([])
const ongoingExams = ref([])
const pendingGrades = ref([])

// 分页相关
const currentPage = ref(1)
const pageSize = ref(10)

const paginatedPendingGrades = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return pendingGrades.value.slice(start, end)
})

const loadStats = async () => {
  try {
    const [coursesRes, classesRes, assignmentsRes, examsRes] = await Promise.all([
      api.get('/courses'),
      api.get('/classes'),
      api.get('/assignments'),
      api.get('/exams')
    ])
    
    if (coursesRes.data.code === 200) {
      stats.value.courseCount = coursesRes.data.data?.length || 0
    }
    if (classesRes.data.code === 200) {
      stats.value.classCount = classesRes.data.data?.length || 0
      
      if (userStore.isStudent() && classesRes.data.data && classesRes.data.data.length > 0) {
        const myClass = classesRes.data.data.find(cls => 
          cls.students && cls.students.some(s => s.id === userStore.user.id)
        )
        if (myClass) {
          studentInfo.value.className = myClass.name
          studentInfo.value.major = myClass.major
        }
      }
    }
    if (assignmentsRes.data.code === 200) {
      stats.value.assignmentCount = assignmentsRes.data.data?.length || 0
    }
    if (examsRes.data.code === 200) {
      stats.value.examCount = examsRes.data.data?.length || 0
    }
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const loadPendingTasks = async () => {
  if (userStore.isStudent()) {
    try {
      const assignmentsRes = await api.get('/assignments')
      if (assignmentsRes.data.code === 200) {
        const assignments = assignmentsRes.data.data || []
        const now = new Date()
        
        for (const assignment of assignments) {
          const deadline = new Date(assignment.deadline)
          if (deadline > now) {
            const submissionsRes = await api.get(`/assignments/${assignment.id}/submissions`)
            if (submissionsRes.data.code === 200) {
              const submissions = submissionsRes.data.data || []
              const hasSubmitted = submissions.some(s => s.student?.id === userStore.user.id)
              if (!hasSubmitted) {
                pendingAssignments.value.push(assignment)
              }
            }
          }
        }
      }
      
      const examsRes = await api.get('/exams')
      if (examsRes.data.code === 200) {
        const exams = examsRes.data.data || []
        const now = new Date()
        ongoingExams.value = exams.filter(exam => {
          const start = new Date(exam.startTime)
          const end = new Date(exam.endTime)
          return now >= start && now <= end
        })
      }
    } catch (error) {
      console.error('加载待办事项失败:', error)
    }
  } else if (userStore.isTeacher()) {
    try {
      const assignmentsRes = await api.get('/assignments')
      if (assignmentsRes.data.code === 200) {
        const assignments = assignmentsRes.data.data || []
        
        for (const assignment of assignments) {
          const submissionsRes = await api.get(`/assignments/${assignment.id}/submissions`)
          if (submissionsRes.data.code === 200) {
            const submissions = submissionsRes.data.data || []
            const ungraded = submissions.filter(s => s.score === null || s.score === undefined)
            ungraded.forEach(submission => {
              pendingGrades.value.push({ assignment, submission })
            })
          }
        }
      }
    } catch (error) {
      console.error('加载待批改作业失败:', error)
    }
  }
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  const date = new Date(dateTime)
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const getRoleType = (role) => {
  const map = {
    ADMIN: 'danger',
    TEACHER: 'warning',
    STUDENT: 'success'
  }
  return map[role] || 'info'
}

const getRoleText = (role) => {
  const map = {
    ADMIN: '管理员',
    TEACHER: '教师',
    STUDENT: '学生'
  }
  return map[role] || role
}

onMounted(async () => {
  loading.value = true
  await loadStats()
  await loadPendingTasks()
  loading.value = false
})
</script>

<style scoped>
.dashboard-container {
  padding: 0;
}

/* Welcome Banner */
.welcome-banner {
  background: linear-gradient(135deg, rgba(26, 95, 63, 0.08) 0%, rgba(45, 134, 89, 0.08) 100%);
  border-radius: 16px;
  padding: 32px 40px;
  margin-bottom: 32px;
  backdrop-filter: blur(8px);
}

.welcome-content {
  max-width: 800px;
}

.welcome-title {
  font-size: 28px;
  font-weight: 600;
  color: #1a5f3f;
  margin: 0 0 12px 0;
  letter-spacing: 0.01em;
}

.welcome-subtitle {
  margin: 0;
}

/* Stats Grid */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 24px;
  margin-bottom: 32px;
}

.stat-card {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 32px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  cursor: default;
  overflow: hidden;
  min-height: 160px;
}

.stat-card::before {
  content: '';
  position: absolute;
  top: 0;
  right: 0;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  opacity: 0.1;
  transition: all 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 16px 48px rgba(26, 95, 63, 0.2);
}

.stat-card:hover::before {
  transform: scale(1.2);
  opacity: 0.15;
}

.stat-icon {
  width: 64px;
  height: 64px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  flex-shrink: 0;
  margin-bottom: 20px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.stat-icon.blue {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.stat-icon.blue::before {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.stat-card:has(.stat-icon.blue)::before {
  background: #667eea;
}

.stat-icon.green {
  background: linear-gradient(135deg, #2d8659 0%, #1a5f3f 100%);
  color: white;
}

.stat-card:has(.stat-icon.green)::before {
  background: #2d8659;
}

.stat-icon.orange {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.stat-card:has(.stat-icon.orange)::before {
  background: #f5576c;
}

.stat-icon.red {
  background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
  color: white;
}

.stat-card:has(.stat-icon.red)::before {
  background: #fa709a;
}

.stat-details {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.stat-label {
  font-size: 15px;
  color: rgba(0, 0, 0, 0.6);
  margin-bottom: 12px;
  font-weight: 600;
  letter-spacing: 0.5px;
  text-transform: uppercase;
}

.stat-value {
  font-size: 48px;
  font-weight: 800;
  background: linear-gradient(135deg, #1a5f3f 0%, #2d8659 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  line-height: 1;
  margin-bottom: 8px;
}

.stat-subtitle {
  font-size: 14px;
  color: rgba(0, 0, 0, 0.5);
  margin-top: auto;
  font-weight: 500;
}

/* Tasks Section */
.tasks-section {
  margin-bottom: 32px;
}

.section-title {
  font-size: 20px;
  font-weight: 600;
  color: #1a5f3f;
  margin: 0 0 20px 0;
  letter-spacing: 0.01em;
}

.task-card {
  padding: 32px;
}

.task-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a5f3f;
  margin: 0 0 20px 0;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.task-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: rgba(26, 95, 63, 0.04);
  border-radius: 12px;
  border: 1px solid rgba(26, 95, 63, 0.08);
  cursor: pointer;
  transition: all 0.3s ease;
}

.task-item:hover {
  background: rgba(26, 95, 63, 0.08);
  border-color: rgba(26, 95, 63, 0.15);
  transform: translateX(4px);
}

.task-info {
  flex: 1;
  min-width: 0;
}

.task-name {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.task-meta {
  font-size: 13px;
  color: rgba(0, 0, 0, 0.45);
}

/* Glass Card Base */
.glass-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(16px) saturate(180%);
  -webkit-backdrop-filter: blur(16px) saturate(180%);
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.4);
  box-shadow: 0 4px 24px rgba(26, 95, 63, 0.08);
}

/* Responsive */
@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .stat-card {
    min-height: 140px;
    padding: 24px;
  }

  .stat-icon {
    width: 56px;
    height: 56px;
    font-size: 28px;
  }

  .stat-value {
    font-size: 40px;
  }

  .task-card {
    padding: 24px 20px;
  }

  .welcome-banner {
    padding: 24px 20px;
  }

  .welcome-title {
    font-size: 22px;
  }
}
</style>
