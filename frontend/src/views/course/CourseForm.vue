<template>
  <div class="course-form">
    <el-card>
      <template #header>
        <span>{{ isEdit ? '编辑课程' : '创建课程' }}</span>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
        <el-form-item label="课程名称" prop="name">
          <el-input 
            v-model="form.name" 
            placeholder="请输入课程名称" 
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
          />
        </el-form-item>
        <el-form-item label="课程介绍" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="请输入课程介绍"
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
          />
        </el-form-item>
        <el-form-item label="课程大纲" prop="syllabus">
          <el-input
            v-model="form.syllabus"
            type="textarea"
            :rows="4"
            placeholder="请输入课程大纲"
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
          />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select 
            v-model="form.status" 
            placeholder="请选择状态" 
            style="width: 100%"
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
          >
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="PUBLISHED" />
            <el-option label="已归档" value="ARCHIVED" />
          </el-select>
          <div v-if="isEdit && originalStatus === 'PUBLISHED'" style="margin-top: 8px; color: #e6a23c; font-size: 12px">
            提示：已发布的课程不可编辑，如需修改请先将状态改为草稿
          </div>
          <div v-if="isEdit && originalStatus === 'ARCHIVED'" style="margin-top: 8px; color: #f56c6c; font-size: 12px">
            提示：已归档的课程不可修改
          </div>
        </el-form-item>

        <el-form-item label="归档时间" prop="archiveTime">
          <el-date-picker
            v-model="form.archiveTime"
            type="datetime"
            placeholder="选择课程归档时间（可选）"
            style="width: 100%"
            :disabled-date="disabledDate"
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DD HH:mm:ss"
            clearable
          />
          <div style="margin-top: 8px; color: #909399; font-size: 12px">
            提示: 归档时间为可选字段，可在学期初创建课程时不设定。若创建期末考试，系统会自动设置归档时间为期末考试结束时间
          </div>
        </el-form-item>
        
        <!-- 关联班级 -->
        <el-form-item label="关联班级">
          <el-select
            v-model="form.classIds"
            multiple
            placeholder="请选择要关联的班级（可选）"
            style="width: 100%"
            filterable
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
          >
            <el-option
              v-for="classItem in availableClasses"
              :key="classItem.id"
              :label="`${classItem.name} (${classItem.major || '未设置专业'})`"
              :value="classItem.id"
            />
          </el-select>
          <div style="margin-top: 8px; color: #909399; font-size: 12px">
            提示：选择班级后，该班级的所有学生将自动加入课程
          </div>
        </el-form-item>

        <!-- 单独添加学生 -->
        <el-form-item label="单独添加学生">
          <el-select
            v-model="form.studentIds"
            multiple
            placeholder="请选择要单独添加的学生（可选）"
            style="width: 100%"
            filterable
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
          >
            <el-option
              v-for="student in availableStudents"
              :key="student.id"
              :label="`${student.realName || student.username} (${student.studentId || '无学号'})`"
              :value="student.id"
            />
          </el-select>
          <div style="margin-top: 8px; color: #909399; font-size: 12px">
            提示：可以单独添加学生，不通过班级
          </div>
        </el-form-item>

        <el-form-item>
          <el-button 
            type="primary" 
            @click="handleSubmit" 
            :loading="submitting"
            :disabled="isEdit && (originalStatus === 'PUBLISHED' || originalStatus === 'ARCHIVED')"
          >保存</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const isEdit = ref(route.query.edit === 'true' || route.path.includes('/edit'))
const submitting = ref(false)
const originalStatus = ref('DRAFT') // 记录原始状态

const form = reactive({
  name: '',
  description: '',
  syllabus: '',
  status: 'DRAFT',
  archiveTime: null,
  teacher: null,
  classIds: [],
  studentIds: []
})

const availableClasses = ref([])
const availableStudents = ref([])

const rules = {
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }]
}

// 禁用过去的日期
const disabledDate = (time) => {
  return time.getTime() < Date.now() - 86400000 // 禁用昨天之前的日期
}

// 加载班级列表
const loadClasses = async () => {
  try {
    const response = await api.get('/classes')
    if (response.data.code === 200) {
      availableClasses.value = response.data.data || []
    }
  } catch (error) {
    console.error('加载班级列表失败', error)
  }
}

// 加载学生列表
const loadStudents = async () => {
  try {
    const response = await api.get('/users', { params: { role: 'STUDENT' } })
    if (response.data.code === 200) {
      availableStudents.value = response.data.data || []
    }
  } catch (error) {
    console.error('加载学生列表失败', error)
  }
}

// 加载课程数据（编辑时）
const loadCourse = async () => {
  try {
    const courseId = route.params.id
    const response = await api.get(`/courses/${courseId}`)
    if (response.data.code === 200 && response.data.data) {
      const course = response.data.data
      form.name = course.name || ''
      form.description = course.description || ''
      form.syllabus = course.syllabus || ''
      form.status = course.status || 'DRAFT'
      form.archiveTime = course.archiveTime || null
      form.teacher = course.teacher
      
      // 记录原始状态，用于判断是否允许编辑
      originalStatus.value = course.status || 'DRAFT'
      
      // 设置已关联的班级和学生
      if (course.classes) {
        form.classIds = course.classes.map(c => c.id)
      }
      if (course.students) {
        form.studentIds = course.students.map(s => s.id)
      }
    }
  } catch (error) {
    ElMessage.error('加载课程数据失败')
    router.push('/courses')
  }
}

const handleSubmit = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    
    submitting.value = true
    try {
      // 设置教师（创建时使用当前登录用户）
      if (!isEdit.value && userStore.isTeacher()) {
        form.teacher = { id: userStore.user.id }
      }
      
      // 准备提交数据
      const submitData = {
        name: form.name,
        description: form.description,
        syllabus: form.syllabus,
        status: form.status,
        archiveTime: form.archiveTime,
        teacher: form.teacher
      }
      
      // 创建或更新课程
      let courseId
      if (isEdit.value) {
        await api.put(`/courses/${route.params.id}`, submitData)
        courseId = route.params.id
      } else {
        const response = await api.post('/courses', submitData)
        if (response.data.code === 200) {
          courseId = response.data.data.id
        }
      }
      
      // 关联班级
      if (courseId) {
        // 如果是编辑模式，先获取当前关联的班级
        if (isEdit.value) {
          const courseResponse = await api.get(`/courses/${courseId}`)
          if (courseResponse.data.code === 200) {
            const currentClasses = courseResponse.data.data.classes || []
            const currentClassIds = currentClasses.map(c => c.id)
            
            // 移除不再关联的班级
            for (const classId of currentClassIds) {
              if (!form.classIds.includes(classId)) {
                await api.delete(`/courses/${courseId}/classes/${classId}`)
              }
            }
            
            // 添加新关联的班级
            for (const classId of form.classIds) {
              if (!currentClassIds.includes(classId)) {
                await api.post(`/courses/${courseId}/classes/${classId}`)
              }
            }
          }
        } else {
          // 创建模式，直接关联班级
          for (const classId of form.classIds) {
            await api.post(`/courses/${courseId}/classes/${classId}`)
          }
        }
        
        // 关联学生（批量添加）
        if (form.studentIds.length > 0) {
          await api.post(`/courses/${courseId}/students/batch-add`, form.studentIds)
        }
      }
      
      ElMessage.success('保存成功')
      router.push('/courses')
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '保存失败')
    } finally {
      submitting.value = false
    }
  })
}

onMounted(async () => {
  await Promise.all([loadClasses(), loadStudents()])
  if (isEdit.value) {
    await loadCourse()
  }
})
</script>

<style scoped>
.course-form {
  padding: 20px;
}
</style>




