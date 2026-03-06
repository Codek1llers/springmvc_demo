<template>
  <div class="course-detail" v-loading="loading">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ course?.name }}</span>
          <div>
            <el-button @click="handleBack">返回</el-button>
            <el-button 
              type="success" 
              @click="handleSyncStudents" 
              v-if="userStore.isTeacher()"
              :loading="syncing"
            >
              同步班级学生
            </el-button>
            <el-button type="primary" @click="handleEdit" v-if="userStore.isTeacher()">
              编辑
            </el-button>
          </div>
        </div>
      </template>
      
      <!-- 课程基本信息 -->
      <el-descriptions :column="2" border>
        <el-descriptions-item label="课程名称">{{ course?.name }}</el-descriptions-item>
        <el-descriptions-item label="授课教师">
          {{ course?.teacher?.realName || course?.teacher?.username || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(course?.status)">
            {{ getStatusText(course?.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDate(course?.createTime) }}</el-descriptions-item>
      </el-descriptions>
      
      <el-divider />
      
      <!-- 课程内容 -->
      <div class="course-content">
        <h3>课程介绍</h3>
        <div v-html="course?.description || '暂无介绍'"></div>
        <h3>课程大纲</h3>
        <div v-html="course?.syllabus || '暂无大纲'"></div>
      </div>
      
      <el-divider />
      
      <!-- 关联班级 -->
      <el-card class="section-card">
        <template #header>
          <div class="section-header">
            <span>关联班级 ({{ course?.classes?.length || 0 }})</span>
            <el-button 
              type="primary" 
              size="small" 
              @click="handleAddClass"
              v-if="userStore.isTeacher()"
            >
              添加班级
            </el-button>
          </div>
        </template>
        <el-table :data="course?.classes || []" v-if="course?.classes?.length > 0">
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
          <el-table-column label="操作" width="100" fixed="right" v-if="userStore.isTeacher()">
            <template #default="scope">
              <el-button 
                size="small"
                :icon="Delete"
                @click="handleRemoveClass(scope.row)"
                class="action-btn action-btn-remove"
              >
                移除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无关联班级" />
      </el-card>
      
      <!-- 课程学生（所有学生：包括班级学生和单独添加的学生） -->
      <el-card class="section-card" style="margin-top: 20px">
        <template #header>
          <div class="section-header">
            <span>课程学生 ({{ allStudents.length }})</span>
            <el-button 
              type="primary" 
              size="small" 
              @click="showAddStudentDialog = true"
              v-if="userStore.isTeacher()"
            >
              添加学生
            </el-button>
          </div>
        </template>
        <el-table :data="allStudents" v-if="allStudents.length > 0">
          <el-table-column prop="studentId" label="学号" width="150" />
          <el-table-column prop="realName" label="姓名" width="120" />
          <el-table-column prop="username" label="用户名" width="150" />
          <el-table-column prop="email" label="邮箱" />
          <el-table-column prop="phone" label="手机号" width="150" />
          <el-table-column label="来源" width="120">
            <template #default="scope">
              <el-tag :type="scope.row.fromClass ? 'success' : 'info'" size="small">
                {{ scope.row.fromClass ? '班级' : '单独添加' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right" v-if="userStore.isTeacher()">
            <template #default="scope">
              <el-button 
                v-if="!scope.row.fromClass"
                size="small"
                :icon="Delete"
                @click="handleRemoveStudent(scope.row)"
                class="action-btn action-btn-remove"
              >
                移除
              </el-button>
              <span v-else style="color: #909399; font-size: 12px">通过班级关联</span>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无学生" />
      </el-card>
    </el-card>

    <!-- 添加学生对话框 -->
    <el-dialog v-model="showAddStudentDialog" title="添加学生" width="800px" @open="handleDialogOpen">
      <el-table
        :data="availableStudents"
        v-loading="loadingStudents"
        @selection-change="handleStudentSelectionChange"
        max-height="400px"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="studentId" label="学号" width="150" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="username" label="用户名" width="150" />
        <el-table-column prop="email" label="邮箱" />
        <el-table-column prop="phone" label="手机号" width="150" />
      </el-table>
      <div style="margin-top: 10px; color: #909399; font-size: 12px">
        已选择 {{ selectedStudentIds.length }} 个学生
      </div>
      <template #footer>
        <el-button @click="showAddStudentDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAddStudents" :loading="addingStudent">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete } from '@element-plus/icons-vue'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const syncing = ref(false)
const course = ref(null)
const showAddStudentDialog = ref(false)
const addingStudent = ref(false)
const loadingStudents = ref(false)

const availableStudents = ref([])
const selectedStudentIds = ref([])

// 计算所有学生（包括班级学生和单独添加的学生）
const allStudents = computed(() => {
  const studentMap = new Map()
  
  // 1. 添加通过班级关联的学生
  if (course.value?.classes) {
    course.value.classes.forEach(classItem => {
      if (classItem.students) {
        classItem.students.forEach(student => {
          if (!studentMap.has(student.id)) {
            studentMap.set(student.id, {
              ...student,
              fromClass: true,
              className: classItem.name
            })
          }
        })
      }
    })
  }
  
  // 2. 添加单独添加的学生
  if (course.value?.students) {
    course.value.students.forEach(student => {
      if (!studentMap.has(student.id)) {
        studentMap.set(student.id, {
          ...student,
          fromClass: false
        })
      }
    })
  }
  
  return Array.from(studentMap.values())
})

const loadCourse = async () => {
  loading.value = true
  try {
    const response = await api.get(`/courses/${route.params.id}`)
    if (response.data.code === 200) {
      course.value = response.data.data
    } else {
      ElMessage.error('加载课程详情失败')
      router.push('/courses')
    }
  } catch (error) {
    ElMessage.error('加载课程详情失败')
    router.push('/courses')
  } finally {
    loading.value = false
  }
}

// 加载学生列表（过滤掉已经在课程中的学生）
const loadStudents = async () => {
  loadingStudents.value = true
  try {
    const response = await api.get('/users', { params: { role: 'STUDENT' } })
    if (response.data.code === 200) {
      const allStudents = response.data.data || []
      
      // 获取已经在课程中的学生ID集合
      const existingStudentIds = new Set()
      
      // 1. 添加通过班级关联的学生
      if (course.value?.classes) {
        course.value.classes.forEach(classItem => {
          if (classItem.students) {
            classItem.students.forEach(student => {
              existingStudentIds.add(student.id)
            })
          }
        })
      }
      
      // 2. 添加单独添加的学生
      if (course.value?.students) {
        course.value.students.forEach(student => {
          existingStudentIds.add(student.id)
        })
      }
      
      // 过滤掉已经在课程中的学生
      availableStudents.value = allStudents.filter(student => !existingStudentIds.has(student.id))
    }
  } catch (error) {
    ElMessage.error('加载学生列表失败')
  } finally {
    loadingStudents.value = false
  }
}

// 跳转到添加班级页面
const handleAddClass = () => {
  router.push(`/courses/${route.params.id}/add-class`)
}

// 学生选择变化
const handleRemoveClass = async (classItem) => {
  try {
    await ElMessageBox.confirm(
      `确定要将班级 "${classItem.name}" 从课程中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const courseId = route.params.id
    const response = await api.delete(`/courses/${courseId}/classes/${classItem.id}`)
    if (response.data.code === 200) {
      ElMessage.success('班级已移除')
      await loadCourse()
    } else {
      ElMessage.error(response.data.message || '移除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '移除失败')
    }
  }
}

// 学生选择变化
const handleStudentSelectionChange = (selection) => {
  selectedStudentIds.value = selection.map(s => s.id)
}

// 添加学生
const handleAddStudents = async () => {
  if (selectedStudentIds.value.length === 0) {
    ElMessage.warning('请至少选择一个学生')
    return
  }
  
  addingStudent.value = true
  try {
    const courseId = route.params.id
    const response = await api.post(`/courses/${courseId}/students/batch-add`, selectedStudentIds.value)
    if (response.data.code === 200) {
      ElMessage.success(response.data.data || `成功添加 ${selectedStudentIds.value.length} 个学生`)
      showAddStudentDialog.value = false
      selectedStudentIds.value = []
      await loadCourse()
    } else {
      ElMessage.error(response.data.message || '添加失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '添加失败')
  } finally {
    addingStudent.value = false
  }
}

// 移除学生
const handleRemoveStudent = async (student) => {
  try {
    await ElMessageBox.confirm(
      `确定要将学生 "${student.realName || student.username}" 从课程中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const courseId = route.params.id
    const response = await api.delete(`/courses/${courseId}/students/${student.id}`)
    if (response.data.code === 200) {
      ElMessage.success('学生已移除')
      await loadCourse()
    } else {
      ElMessage.error(response.data.message || '移除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '移除失败')
    }
  }
}

// 对话框打开时加载学生列表
const handleDialogOpen = () => {
  selectedStudentIds.value = [] // 清空之前的选择
  loadStudents()
}

// 返回
const handleBack = () => {
  router.push('/courses')
}

// 编辑
const handleEdit = () => {
  router.push(`/courses/${route.params.id}/edit`)
}

// 同步班级学生
const handleSyncStudents = async () => {
  try {
    await ElMessageBox.confirm(
      '此操作将自动将所有关联班级的学生添加到课程中，确定继续吗？',
      '同步班级学生',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
    
    syncing.value = true
    const courseId = route.params.id
    const response = await api.post(`/courses/${courseId}/sync-students`)
    
    if (response.data.code === 200) {
      ElMessage.success(response.data.data || '同步成功')
      await loadCourse()
    } else {
      ElMessage.error(response.data.message || '同步失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('同步失败:', error)
      ElMessage.error(error.response?.data?.message || '同步失败')
    }
  } finally {
    syncing.value = false
  }
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const getStatusType = (status) => {
  const map = {
    DRAFT: 'info',
    PUBLISHED: 'success',
    ARCHIVED: 'warning'
  }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = {
    DRAFT: '草稿',
    PUBLISHED: '已发布',
    ARCHIVED: '已归档'
  }
  return map[status] || status
}

onMounted(async () => {
  await loadCourse()
})
</script>

<style scoped>
.course-detail {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.course-content {
  margin-top: 20px;
}

.course-content h3 {
  margin-top: 20px;
  margin-bottom: 10px;
}

.section-card {
  margin-top: 20px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 操作按钮样式 */
.action-btn {
  border: 1px solid;
  font-size: 12px;
  padding: 4px 8px;
  transition: all 0.3s ease;
  white-space: nowrap;
}

.action-btn-remove {
  color: #f56c6c;
  border-color: #f56c6c;
  background: #fef0f0;
}

.action-btn-remove:hover {
  background: #f56c6c;
  color: #ffffff;
  border-color: #f56c6c;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(245, 108, 108, 0.3);
}
</style>




