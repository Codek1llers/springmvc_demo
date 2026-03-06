<template>
  <div class="assignment-create">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>创建作业</span>
          <el-button @click="$router.back()">返回</el-button>
        </div>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
        <el-form-item label="作业标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入作业标题" />
        </el-form-item>
        
        <el-form-item label="课程" prop="courseId">
          <el-select 
            v-model="form.courseId" 
            placeholder="请选择课程" 
            style="width: 100%"
            @change="handleCourseChange"
          >
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="course.name"
              :value="course.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="班级" prop="classId">
          <el-select 
            v-model="form.classId" 
            placeholder="请先选择课程" 
            style="width: 100%"
            :disabled="!form.courseId"
          >
            <el-option
              v-for="classItem in availableClasses"
              :key="classItem.id"
              :label="classItem.name"
              :value="classItem.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="截止时间" prop="deadline">
          <el-date-picker
            v-model="form.deadline"
            type="datetime"
            placeholder="请选择截止时间"
            style="width: 100%"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DDTHH:mm:ss"
          />
        </el-form-item>

        <el-form-item label="作业要求" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="10"
            placeholder="请输入作业要求（支持HTML格式，可使用&lt;p&gt;、&lt;br&gt;等标签）"
            show-word-limit
            maxlength="5000"
          />
          <div style="margin-top: 8px; color: #909399; font-size: 12px">
            提示：可以使用HTML标签格式化文本，如 &lt;p&gt;段落&lt;/p&gt;、&lt;br&gt;换行、&lt;strong&gt;加粗&lt;/strong&gt; 等
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            创建作业
          </el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const submitting = ref(false)
const courses = ref([])
const classes = ref([])

const form = reactive({
  title: '',
  description: '',
  courseId: null,
  classId: null,
  deadline: ''
})

const rules = {
  title: [
    { required: true, message: '请输入作业标题', trigger: 'blur' }
  ],
  courseId: [
    { required: true, message: '请选择课程', trigger: 'change' }
  ],
  classId: [
    { required: true, message: '请选择班级', trigger: 'change' }
  ],
  deadline: [
    { required: true, message: '请选择截止时间', trigger: 'change' }
  ],
  description: [
    { required: true, message: '请输入作业要求', trigger: 'blur' }
  ]
}

const availableClasses = ref([])

const loadCourses = async () => {
  try {
    const params = {}
    if (userStore.isTeacher()) {
      params.teacherId = userStore.user.id
    }
    const response = await api.get('/courses', { params })
    if (response.data.code === 200) {
      courses.value = response.data.data || []
    }
  } catch (error) {
    ElMessage.error('加载课程列表失败')
  }
}

const loadClasses = async () => {
  try {
    const response = await api.get('/classes')
    if (response.data.code === 200) {
      classes.value = response.data.data || []
    }
  } catch (error) {
    ElMessage.error('加载班级列表失败')
  }
}

const handleCourseChange = async (courseId) => {
  form.classId = null
  
  // 加载该课程的详细信息以获取关联的班级
  try {
    const response = await api.get(`/courses/${courseId}`)
    if (response.data.code === 200 && response.data.data) {
      const course = response.data.data
      if (course.classes && course.classes.length > 0) {
        availableClasses.value = course.classes
      } else {
        // 如果没有关联班级，显示所有班级供选择
        availableClasses.value = classes.value
      }
    } else {
      availableClasses.value = classes.value
    }
  } catch (error) {
    // 如果获取课程详情失败，显示所有班级
    availableClasses.value = classes.value
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return

    // 验证截止时间
    if (new Date(form.deadline) <= new Date()) {
      ElMessage.warning('截止时间必须晚于当前时间')
      return
    }

    submitting.value = true
    try {
      // 格式化时间为本地时区的ISO格式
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

      const assignmentData = {
        title: form.title,
        description: form.description,
        course: { id: form.courseId },
        classEntity: { id: form.classId },
        deadline: formatDateTime(form.deadline)
      }

      const response = await api.post('/assignments', assignmentData)
      if (response.data.code === 200) {
        ElMessage.success('创建作业成功')
        router.push('/assignments')
      } else {
        ElMessage.error(response.data.message || '创建作业失败')
      }
    } catch (error) {
      console.error('创建作业失败:', error)
      ElMessage.error(error.response?.data?.message || '创建作业失败')
    } finally {
      submitting.value = false
    }
  })
}

onMounted(() => {
  loadCourses()
  loadClasses()
})
</script>

<style scoped>
.assignment-create {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

:deep(.el-card__header) {
  background-color: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
}

:deep(.el-form-item__label) {
  font-weight: 500;
  color: #606266;
}


:deep(.el-input__inner),
:deep(.el-textarea__inner) {
  transition: border-color 0.2s;
}

:deep(.el-input__inner:focus),
:deep(.el-textarea__inner:focus) {
  border-color: #409eff;
}

:deep(.el-select) {
  width: 100%;
}
</style>
