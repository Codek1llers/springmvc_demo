<template>
  <div class="add-class-to-course">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>添加班级到课程</span>
        </div>
      </template>

      <div class="course-info" v-if="course">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="课程名称">{{ course.name }}</el-descriptions-item>
          <el-descriptions-item label="授课教师">
            {{ course.teacher?.realName || course.teacher?.username || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <el-divider />

      <el-form :model="form" ref="formRef" label-width="120px" style="max-width: 800px">
        <el-form-item label="选择班级" required>
          <el-select
            v-model="selectedClassIds"
            multiple
            placeholder="请选择要关联的班级（可多选）"
            style="width: 100%"
            filterable
            collapse-tags
            collapse-tags-tooltip
            :max-collapse-tags="3"
          >
            <el-option
              v-for="classItem in availableClasses"
              :key="classItem.id"
              :label="`${classItem.name} - ${classItem.grade || '未设置'} - ${classItem.major || '未设置专业'}`"
              :value="classItem.id"
              :disabled="isClassAlreadyLinked(classItem.id)"
            >
              <div style="display: flex; justify-content: space-between; align-items: center;">
                <span>{{ classItem.name }}</span>
                <el-tag size="small" type="info">{{ classItem.major || '未设置专业' }}</el-tag>
              </div>
            </el-option>
          </el-select>
          <div style="margin-top: 8px; color: #909399; font-size: 12px">
            已选择 {{ selectedClassIds.length }} 个班级
            <span v-if="selectedClassIds.length > 0">
              (点击后将自动同步这些班级的所有学生到课程)
            </span>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            确定添加
          </el-button>
          <el-button @click="handleBack">取消</el-button>
        </el-form-item>
      </el-form>

      <el-divider />

      <!-- 已关联的班级列表 -->
      <div class="linked-classes">
        <h3>已关联班级 ({{ course?.classes?.length || 0 }})</h3>
        <el-table :data="course?.classes || []" v-if="course?.classes?.length > 0" style="margin-top: 16px">
          <el-table-column prop="name" label="班级名称" width="200" />
          <el-table-column prop="grade" label="年级" width="120" />
          <el-table-column prop="major" label="专业" width="200" />
          <el-table-column label="班主任" width="120">
            <template #default="scope">
              {{ scope.row.teacher?.realName || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="学生人数" width="100" align="center">
            <template #default="scope">
              {{ scope.row.students?.length || 0 }}
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无关联班级" :image-size="100" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/api'

const route = useRoute()
const router = useRouter()

const formRef = ref()
const submitting = ref(false)
const course = ref(null)
const availableClasses = ref([])
const selectedClassIds = ref([])

const form = {
  classIds: []
}

// 加载课程详情
const loadCourseDetail = async () => {
  try {
    const courseId = route.params.id
    const response = await api.get(`/courses/${courseId}`)
    if (response.data.code === 200) {
      course.value = response.data.data
    }
  } catch (error) {
    ElMessage.error('加载课程详情失败')
  }
}

// 加载可用班级列表
const loadAvailableClasses = async () => {
  try {
    const response = await api.get('/classes')
    if (response.data.code === 200) {
      availableClasses.value = response.data.data || []
    }
  } catch (error) {
    ElMessage.error('加载班级列表失败')
  }
}

// 检查班级是否已关联
const isClassAlreadyLinked = (classId) => {
  return course.value?.classes?.some(c => c.id === classId) || false
}

// 提交添加
const handleSubmit = async () => {
  if (selectedClassIds.value.length === 0) {
    ElMessage.warning('请至少选择一个班级')
    return
  }

  submitting.value = true
  try {
    const courseId = route.params.id
    const response = await api.post(`/courses/${courseId}/classes/batch`, {
      classIds: selectedClassIds.value
    })
    
    if (response.data.code === 200) {
      ElMessage.success('班级添加成功')
      router.push(`/courses/${courseId}`)
    } else {
      ElMessage.error(response.data.message || '添加失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '添加失败')
  } finally {
    submitting.value = false
  }
}

const handleBack = () => {
  const courseId = route.params.id
  router.push(`/courses/${courseId}`)
}

onMounted(async () => {
  await loadCourseDetail()
  await loadAvailableClasses()
})
</script>

<style scoped>
.add-class-to-course {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 16px;
  font-weight: 600;
}

.course-info {
  margin-bottom: 20px;
}

.linked-classes {
  margin-top: 20px;
}

.linked-classes h3 {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
}
</style>
