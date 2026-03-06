<template>
  <div class="experiment-create">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ isEdit ? '编辑实验' : '创建实验' }}</span>
        </div>
      </template>
      
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
        <el-form-item label="实验名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入实验名称" />
        </el-form-item>
        
        <el-form-item label="所属课程" prop="courseId">
          <el-select v-model="form.courseId" placeholder="请选择课程" style="width: 100%">
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="course.name"
              :value="course.id"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="所属班级" prop="classId">
          <el-select v-model="form.classId" placeholder="请选择班级" style="width: 100%">
            <el-option
              v-for="cls in classes"
              :key="cls.id"
              :label="cls.name"
              :value="cls.id"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="截止时间" prop="deadline">
          <el-date-picker
            v-model="form.deadline"
            type="datetime"
            placeholder="请选择截止时间"
            style="width: 100%"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
          <div style="color: #999; font-size: 12px; margin-top: 5px;">
            不设置截止时间则学生可以随时提交
          </div>
        </el-form-item>
        
        <el-form-item label="实验描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="请输入实验描述"
          />
        </el-form-item>
        
        <el-form-item label="实验要求" prop="requirement">
          <el-input
            v-model="form.requirement"
            type="textarea"
            :rows="6"
            placeholder="请输入实验要求"
          />
        </el-form-item>
        
        <el-form-item label="测试用例" prop="testCases">
          <el-input
            v-model="form.testCases"
            type="textarea"
            :rows="8"
            placeholder='请输入测试用例（JSON格式）&#10;例如：&#10;[&#10;  {&#10;    "input": "5",&#10;    "expectedOutput": "120"&#10;  }&#10;]'
          />
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="loading">
            {{ isEdit ? '更新' : '创建' }}
          </el-button>
          <el-button @click="handleCancel">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const courses = ref([])
const classes = ref([])

const isEdit = computed(() => !!route.params.id)

const form = reactive({
  title: '',
  courseId: null,
  classId: null,
  deadline: null,
  description: '',
  requirement: '',
  testCases: ''
})

const rules = {
  title: [{ required: true, message: '请输入实验名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  classId: [{ required: true, message: '请选择班级', trigger: 'change' }],
  requirement: [{ required: true, message: '请输入实验要求', trigger: 'blur' }]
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

const loadClasses = async () => {
  try {
    const response = await api.get('/classes')
    if (response.data.code === 200) {
      classes.value = response.data.data
    }
  } catch (error) {
    ElMessage.error('加载班级列表失败')
  }
}

const loadExperiment = async () => {
  if (!isEdit.value) return
  
  try {
    const response = await api.get(`/experiments/${route.params.id}`)
    if (response.data.code === 200) {
      const exp = response.data.data
      form.title = exp.title
      form.courseId = exp.course?.id
      form.classId = exp.classEntity?.id
      form.deadline = exp.deadline
      form.description = exp.description || ''
      form.requirement = exp.requirement || ''
      form.testCases = exp.testCases || ''
    }
  } catch (error) {
    ElMessage.error('加载实验信息失败')
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    
    loading.value = true
    const data = {
      title: form.title,
      course: { id: form.courseId },
      classEntity: { id: form.classId },
      deadline: form.deadline,
      description: form.description,
      requirement: form.requirement,
      testCases: form.testCases
    }
    
    let response
    if (isEdit.value) {
      response = await api.put(`/experiments/${route.params.id}`, data)
    } else {
      response = await api.post('/experiments', data)
    }
    
    if (response.data.code === 200) {
      ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
      // 延迟跳转，确保消息显示完成
      setTimeout(() => {
        router.push('/experiments')
      }, 500)
    } else {
      ElMessage.error(response.data.message || '操作失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('提交失败:', error)
      ElMessage.error(error.response?.data?.message || '操作失败')
    }
  } finally {
    loading.value = false
  }
}

const handleCancel = () => {
  router.push('/experiments')
}

onMounted(() => {
  loadCourses()
  loadClasses()
  loadExperiment()
})
</script>

<style scoped>
.experiment-create {
  padding: 20px;
  max-width: 900px;
  margin: 0 auto;
}

.card-header {
  font-size: 18px;
  font-weight: 600;
}
</style>
