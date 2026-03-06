<template>
  <div class="exam-create">
    <el-card>
      <template #header>
        <div class="card-header">
          <el-button link @click="handleBack">
            <el-icon><ArrowLeft /></el-icon>
            返回
          </el-button>
          <span>创建考试</span>
        </div>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
        <!-- 基本信息 -->
        <el-divider content-position="left">基本信息</el-divider>
        
        <el-form-item label="考试名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入考试名称" />
        </el-form-item>

        <el-form-item label="选择课程" prop="courseId">
          <el-select 
            v-model="form.courseId" 
            placeholder="请选择课程" 
            filterable
            @change="handleCourseChange" 
            style="width: 100%"
          >
            <el-option 
              v-for="course in courses" 
              :key="course.id" 
              :label="course.name" 
              :value="course.id" 
            />
          </el-select>
        </el-form-item>

        <el-form-item label="选择班级" prop="classId">
          <el-select 
            v-model="form.classId" 
            placeholder="请选择班级" 
            filterable
            style="width: 100%"
          >
            <el-option 
              v-for="cls in classes" 
              :key="cls.id" 
              :label="cls.name" 
              :value="cls.id" 
            />
          </el-select>
        </el-form-item>

        <el-form-item label="考试类型" prop="examType">
          <el-select 
            v-model="form.examType" 
            placeholder="请选择考试类型" 
            style="width: 100%"
          >
            <el-option label="常规测验" value="REGULAR" />
            <el-option label="期中考试" value="MIDTERM" />
            <el-option label="期末考试" value="FINAL" />
            <el-option label="补考" value="MAKEUP" />
          </el-select>
          <div style="margin-top: 8px; color: #909399; font-size: 12px">
            提示:期末考试结束时间会自动设置为课程归档时间
          </div>
        </el-form-item>

        <el-form-item label="考试时长" prop="duration">
          <el-input-number v-model="form.duration" :min="1" :max="300" @change="updateEndTime" />
          <span style="margin-left: 10px; color: #999;">分钟</span>
        </el-form-item>

        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            placeholder="选择开始时间"
            style="width: 100%"
            @change="updateEndTime"
          />
        </el-form-item>

        <el-form-item label="结束时间">
          <el-input :value="endTimeDisplay" disabled />
          <span style="color: #999; font-size: 12px; margin-left: 10px;">
            自动根据开始时间和考试时长计算
          </span>
        </el-form-item>

        <!-- 选择题目 -->
        <el-divider content-position="left">
          选择题目
          <el-button type="primary" size="small" @click="showQuestionSelector" style="margin-left: 10px;">
            从题库选择
          </el-button>
        </el-divider>

        <el-alert
          v-if="selectedQuestions.length === 0"
          title="还未选择题目"
          type="warning"
          :closable="false"
          style="margin-bottom: 20px;"
        />

        <el-table :data="selectedQuestions" style="width: 100%; margin-bottom: 20px;" v-else>
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="content" label="题目内容" show-overflow-tooltip />
          <el-table-column prop="type" label="题型" width="100">
            <template #default="scope">
              {{ getQuestionTypeText(scope.row.type) }}
            </template>
          </el-table-column>
          <el-table-column label="分值" width="180">
            <template #default="scope">
              <div style="display: flex; align-items: center; gap: 8px;">
                <el-input-number
                  v-model="scope.row.score"
                  :min="1"
                  :max="100"
                  size="small"
                  style="width: 120px;"
                />
                <span>分</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100">
            <template #default="scope">
              <el-button link type="danger" @click="removeQuestion(scope.$index)">
                移除
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="loading">
            创建考试
          </el-button>
          <el-button @click="handleBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 题目选择对话框 -->
    <el-dialog v-model="questionDialogVisible" title="选择题目" width="70%" @close="handleDialogClose">
      <el-form :inline="true">
        <el-form-item label="课程">
          <el-select 
            v-model="questionSearch.courseId" 
            placeholder="全部" 
            clearable
            filterable
            style="width: 200px"
            @change="loadQuestions"
          >
            <el-option 
              v-for="course in courses" 
              :key="course.id" 
              :label="course.name" 
              :value="course.id" 
            />
          </el-select>
        </el-form-item>
        <el-form-item label="题型">
          <el-select 
            v-model="questionSearch.type" 
            placeholder="全部" 
            clearable
            style="width: 150px"
            @change="loadQuestions"
          >
            <el-option label="单选题" value="SINGLE_CHOICE" />
            <el-option label="多选题" value="MULTIPLE_CHOICE" />
            <el-option label="判断题" value="TRUE_FALSE" />
            <el-option label="填空题" value="FILL_BLANK" />
            <el-option label="简答题" value="SHORT_ANSWER" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select 
            v-model="questionSearch.difficulty" 
            placeholder="全部" 
            clearable
            style="width: 120px"
            @change="loadQuestions"
          >
            <el-option label="简单" value="EASY" />
            <el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
        </el-form-item>
      </el-form>

      <el-table
        ref="questionTableRef"
        :data="questions"
        @selection-change="handleSelectionChange"
        style="width: 100%"
        max-height="400"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="content" label="题目内容" show-overflow-tooltip />
        <el-table-column prop="type" label="题型" width="100">
          <template #default="scope">
            {{ getQuestionTypeText(scope.row.type) }}
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="100">
          <template #default="scope">
            <el-tag :type="getDifficultyType(scope.row.difficulty)" size="small">
              {{ getDifficultyText(scope.row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-button @click="questionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleConfirmSelection">
          确定（已选 {{ tempSelectedQuestions.length }} 题）
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const formRef = ref(null)
const questionTableRef = ref(null)
const loading = ref(false)
const questionDialogVisible = ref(false)

const courses = ref([])
const classes = ref([])
const questions = ref([])
const selectedQuestions = ref([])
const tempSelectedQuestions = ref([])

const form = reactive({
  name: '',
  courseId: null,
  classId: null,
  examType: 'REGULAR',
  duration: 60,
  startTime: null,
  endTime: null
})

const endTimeDisplay = computed(() => {
  if (!form.startTime || !form.duration) {
    return '请先选择开始时间和考试时长'
  }
  const start = new Date(form.startTime)
  const end = new Date(start.getTime() + form.duration * 60 * 1000)
  return end.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
})

const updateEndTime = () => {
  if (form.startTime && form.duration) {
    const start = new Date(form.startTime)
    form.endTime = new Date(start.getTime() + form.duration * 60 * 1000)
  }
}

const questionSearch = reactive({
  courseId: null,
  type: null,
  difficulty: null
})

const rules = {
  name: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  classId: [{ required: true, message: '请选择班级', trigger: 'change' }],
  examType: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  duration: [{ required: true, message: '请设置考试时长', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }]
}

const loadCourses = async () => {
  try {
    const response = await api.get('/courses')
    if (response.data.code === 200) {
      courses.value = response.data.data
    }
  } catch (error) {
    ElMessage.error('加载课程列表失败')
  }
}

const handleCourseChange = async (courseId) => {
  form.classId = null
  if (courseId) {
    try {
      const response = await api.get('/classes', { params: { courseId } })
      if (response.data.code === 200) {
        classes.value = response.data.data
      }
    } catch (error) {
      ElMessage.error('加载班级列表失败')
    }
  }
}

const loadQuestions = async () => {
  try {
    const params = {}
    if (questionSearch.courseId) params.courseId = questionSearch.courseId
    if (questionSearch.type) params.type = questionSearch.type
    if (questionSearch.difficulty) params.difficulty = questionSearch.difficulty

    const response = await api.get('/questions', { params })
    if (response.data.code === 200) {
      questions.value = response.data.data
    }
  } catch (error) {
    ElMessage.error('加载题目列表失败')
  }
}

const showQuestionSelector = () => {
  questionSearch.courseId = form.courseId
  loadQuestions()
  questionDialogVisible.value = true
}

const handleDialogClose = () => {
  tempSelectedQuestions.value = []
  if (questionTableRef.value) {
    questionTableRef.value.clearSelection()
  }
}

const handleSelectionChange = (selection) => {
  tempSelectedQuestions.value = selection
}

const handleConfirmSelection = () => {
  // 添加新选择的题目，避免重复
  const existingIds = selectedQuestions.value.map(q => q.id)
  tempSelectedQuestions.value.forEach(question => {
    if (!existingIds.includes(question.id)) {
      selectedQuestions.value.push({
        ...question,
        score: 5 // 默认分值
      })
    }
  })
  questionDialogVisible.value = false
  ElMessage.success(`已添加 ${tempSelectedQuestions.value.length} 道题目`)
}

const removeQuestion = (index) => {
  selectedQuestions.value.splice(index, 1)
}

const handleSubmit = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    if (selectedQuestions.value.length === 0) {
      ElMessage.warning('请至少选择一道题目')
      return
    }

    // 自动计算结束时间
    updateEndTime()

    if (!form.endTime || new Date(form.startTime) >= new Date(form.endTime)) {
      ElMessage.warning('结束时间必须晚于开始时间，请检查考试时长设置')
      return
    }

    loading.value = true
    try {
      // 格式化时间为本地时区的ISO格式（YYYY-MM-DDTHH:mm:ss）
      const formatDateTime = (date) => {
        if (!date) return null
        const d = new Date(date)
        const year = d.getFullYear()
        const month = String(d.getMonth() + 1).padStart(2, '0')
        const day = String(d.getDate()).padStart(2, '0')
        const hours = String(d.getHours()).padStart(2, '0')
        const minutes = String(d.getMinutes()).padStart(2, '0')
        const seconds = String(d.getSeconds()).padStart(2, '0')
        return `${year}-${month}-${day}T${hours}:${minutes}:${seconds}`
      }

      // 构建考试数据
      const examData = {
        name: form.name,
        course: { id: form.courseId },
        classEntity: { id: form.classId },
        examType: form.examType,
        duration: form.duration,
        startTime: formatDateTime(form.startTime),
        endTime: formatDateTime(form.endTime),
        status: 'NOT_STARTED',
        examQuestions: selectedQuestions.value.map((q, index) => ({
          question: { id: q.id },
          score: q.score,
          orderIndex: index + 1
        }))
      }

      const response = await api.post('/exams', examData)
      if (response.data.code === 200) {
        ElMessage.success('创建成功')
        
        // 如果是期末考试,自动更新课程归档时间(仅在课程未设置归档时间时)
        if (form.examType === 'FINAL') {
          try {
            // 获取当前课程信息
            const courseResponse = await api.get(`/courses/${form.courseId}`)
            if (courseResponse.data.code === 200) {
              const course = courseResponse.data.data
              
              // 如果课程还没有设置归档时间,或者期末考试结束时间晚于当前归档时间,则更新
              if (!course.archiveTime || new Date(formatDateTime(form.endTime)) > new Date(course.archiveTime)) {
                await api.put(`/courses/${form.courseId}`, {
                  archiveTime: formatDateTime(form.endTime)
                })
                ElMessage.success('已自动设置课程归档时间为期末考试结束时间')
              }
            }
          } catch (error) {
            console.error('更新课程归档时间失败', error)
            ElMessage.warning('期末考试创建成功,但更新课程归档时间失败')
          }
        }
        
        router.push('/exams')
      } else {
        ElMessage.error(response.data.message || '创建失败')
      }
    } catch (error) {
      console.error('创建考试失败:', error)
      ElMessage.error('创建失败: ' + (error.response?.data?.message || error.message))
    } finally {
      loading.value = false
    }
  })
}

const handleBack = () => {
  router.back()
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
  loadCourses()
})
</script>

<style scoped>
.exam-create {
  padding: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

:deep(.el-divider__text) {
  font-weight: bold;
}
</style>
