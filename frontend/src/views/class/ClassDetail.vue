<template>
  <div class="class-detail" v-loading="loading">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>班级详情</span>
          <div>
            <el-button @click="handleBack">返回</el-button>
            <el-button 
              type="primary" 
              @click="handleEdit" 
              v-if="userStore.isTeacher() && isTeacherClass"
            >
              编辑
            </el-button>
          </div>
        </div>
      </template>

      <!-- 班级基本信息 -->
      <el-descriptions :column="2" border v-if="classInfo">
        <el-descriptions-item label="班级名称">{{ classInfo.name }}</el-descriptions-item>
        <el-descriptions-item label="年级">{{ classInfo.grade || '-' }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ classInfo.major || '-' }}</el-descriptions-item>
        <el-descriptions-item label="班主任">
          {{ classInfo.teacher?.realName || classInfo.teacher?.username || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="学生人数">{{ classInfo.students?.length || 0 }} 人</el-descriptions-item>
        <el-descriptions-item label="成立时间">{{ formatDate(classInfo.createTime) }}</el-descriptions-item>
      </el-descriptions>

      <!-- 学生名单 -->
      <el-card class="section-card" style="margin-top: 20px">
        <template #header>
          <div class="section-header">
            <span>学生名单 ({{ classInfo?.students?.length || 0 }})</span>
            <el-button type="primary" size="small" @click="handleOpenAddStudentDialog"
                       v-if="userStore.isTeacher() && isTeacherClass">
              添加学生
            </el-button>
          </div>
        </template>
        <el-table :data="classInfo?.students || []" v-if="classInfo?.students?.length > 0">
          <el-table-column prop="studentId" label="学号" width="150" />
          <el-table-column prop="realName" label="姓名" width="120" />
          <el-table-column prop="username" label="用户名" width="150" />
          <el-table-column prop="email" label="邮箱" />
          <el-table-column prop="phone" label="手机号" width="150" />
          <el-table-column label="操作" width="100" fixed="right" v-if="userStore.isTeacher() && isTeacherClass">
            <template #default="scope">
              <el-button 
                size="small"
                :icon="Delete"
                @click="handleRemoveStudent(scope.row)"
                class="action-btn action-btn-remove"
              >
                移除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无学生" />
      </el-card>

      <!-- 关联课程列表 -->
      <el-card class="section-card" style="margin-top: 20px">
        <template #header>
          <span>关联课程 ({{ classInfo?.courses?.length || 0 }})</span>
        </template>
        <el-table :data="classInfo?.courses || []" v-if="classInfo?.courses?.length > 0">
          <el-table-column prop="name" label="课程名称" />
          <el-table-column prop="teacher.realName" label="授课教师" width="120" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="scope">
              <el-tag :type="getCourseStatusType(scope.row.status)">
                {{ getCourseStatusText(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" width="180">
            <template #default="scope">
              {{ formatDate(scope.row.createTime) }}
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无关联课程" />
      </el-card>
    </el-card>

    <!-- 添加学生对话框 -->
    <el-dialog v-model="showAddStudentDialog" title="添加学生" width="800px">
      <el-tabs v-model="addStudentTab" @tab-change="handleTabChange">
        <!-- Tab1: 通过学号添加 -->
        <el-tab-pane label="通过学号添加" name="byStudentId">
          <el-form :model="addStudentForm" :rules="addStudentRules" ref="addStudentFormRef" label-width="100px" style="margin-top: 20px">
            <el-form-item label="学号" prop="studentId">
              <el-input v-model="addStudentForm.studentId" placeholder="请输入学生学号" />
              <div style="margin-top: 8px; color: #909399; font-size: 12px">
                提示：请输入学生的学号，系统将自动查找并添加到班级
              </div>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        
        <!-- Tab2: 从列表选择 -->
        <el-tab-pane label="从列表选择" name="fromList">
          <div style="margin-top: 20px">
            <el-form :inline="true" style="margin-bottom: 15px">
              <el-form-item label="搜索">
                <el-input 
                  v-model="studentSearchKeyword" 
                  placeholder="可搜索学号、姓名、用户名" 
                  clearable 
                  style="width: 250px"
                  @keyup.enter="loadUnassignedStudents"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="loadUnassignedStudents">搜索</el-button>
                <el-button @click="handleResetStudentSearch">重置</el-button>
              </el-form-item>
            </el-form>
            
            <el-table 
              :data="unassignedStudents" 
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
          </div>
        </el-tab-pane>
      </el-tabs>
      
      <template #footer>
        <el-button @click="showAddStudentDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          @click="handleAddStudent" 
          :loading="addingStudent"
          :disabled="addStudentTab === 'fromList' && selectedStudentIds.length === 0"
        >
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const classInfo = ref(null)
const showAddStudentDialog = ref(false)
const addingStudent = ref(false)
const addStudentFormRef = ref()
const addStudentTab = ref('byStudentId') // Tab切换：'byStudentId' 或 'fromList'

// 通过学号添加的表单
const addStudentForm = reactive({
  studentId: ''
})

const addStudentRules = {
  studentId: [
    { required: true, message: '请输入学号', trigger: 'blur' }
  ]
}

// 从列表选择的相关数据
const unassignedStudents = ref([])
const loadingStudents = ref(false)
const selectedStudentIds = ref([])
const studentSearchKeyword = ref('')

// 加载班级详情
const loadClassDetail = async () => {
  loading.value = true
  try {
    const classId = route.params.id
    const response = await api.get(`/classes/${classId}`)
    if (response.data.code === 200) {
      classInfo.value = response.data.data
    } else {
      ElMessage.error('加载班级详情失败')
      router.push('/classes')
    }
  } catch (error) {
    ElMessage.error('加载班级详情失败')
    router.push('/classes')
  } finally {
    loading.value = false
  }
}

// Tab切换处理
const handleTabChange = (tabName) => {
  if (tabName === 'fromList') {
    // 切换到列表选择时，加载未分班学生
    loadUnassignedStudents()
  }
}

// 加载未分班学生列表
const loadUnassignedStudents = async () => {
  loadingStudents.value = true
  try {
    // 使用后端接口获取未分班学生
    const response = await api.get('/users', { 
      params: { 
        role: 'STUDENT',
        unassigned: true  // 获取未分班学生
      } 
    })
    if (response.data.code === 200) {
      let students = response.data.data || []
      
      // 过滤掉当前班级的学生（避免重复添加）
      const classStudentIds = new Set((classInfo.value?.students || []).map(s => s.id))
      students = students.filter(s => !classStudentIds.has(s.id))
      
      // 如果有搜索关键词，进行前端过滤
      if (studentSearchKeyword.value && studentSearchKeyword.value.trim()) {
        const keyword = studentSearchKeyword.value.trim().toLowerCase()
        students = students.filter(s => 
          (s.studentId && s.studentId.toLowerCase().includes(keyword)) ||
          (s.realName && s.realName.toLowerCase().includes(keyword)) ||
          (s.username && s.username.toLowerCase().includes(keyword))
        )
      }
      
      unassignedStudents.value = students
    }
  } catch (error) {
    console.error('加载学生列表失败:', error)
    ElMessage.error('加载学生列表失败: ' + (error.response?.data?.message || error.message))
  } finally {
    loadingStudents.value = false
  }
}

// 重置学生搜索
const handleResetStudentSearch = () => {
  studentSearchKeyword.value = ''
  loadUnassignedStudents()
}

// 学生选择变化
const handleStudentSelectionChange = (selection) => {
  selectedStudentIds.value = selection.map(s => s.id)
}

// 添加学生（支持两种方式）
const handleAddStudent = async () => {
  if (addStudentTab.value === 'byStudentId') {
    // 方式1：通过学号添加
    await addStudentFormRef.value.validate(async (valid) => {
      if (!valid) {
        return
      }
      
      addingStudent.value = true
      try {
        const classId = route.params.id
        const response = await api.post(`/classes/${classId}/students/by-student-id`, null, {
          params: { studentId: addStudentForm.studentId }
        })
        if (response.data.code === 200) {
          ElMessage.success('学生已添加到班级')
          showAddStudentDialog.value = false
          addStudentForm.studentId = ''
          // 重新加载班级详情
          loadClassDetail()
        } else {
          ElMessage.error(response.data.message || '添加失败')
        }
      } catch (error) {
        ElMessage.error(error.response?.data?.message || '添加失败')
      } finally {
        addingStudent.value = false
      }
    })
  } else {
    // 方式2：从列表批量添加
    if (selectedStudentIds.value.length === 0) {
      ElMessage.warning('请至少选择一个学生')
      return
    }
    
    addingStudent.value = true
    try {
      const classId = route.params.id
      const response = await api.post(`/classes/${classId}/students/batch`, selectedStudentIds.value)
      if (response.data.code === 200) {
        ElMessage.success(`成功添加 ${selectedStudentIds.value.length} 个学生`)
        showAddStudentDialog.value = false
        selectedStudentIds.value = []
        studentSearchKeyword.value = ''
        // 重新加载班级详情
        loadClassDetail()
      } else {
        ElMessage.error(response.data.message || '添加失败')
      }
    } catch (error) {
      // 显示详细的错误信息
      const errorMsg = error.response?.data?.message || error.message || '添加失败'
      // 如果错误信息包含"成功添加"，说明部分成功，使用warning
      if (errorMsg.includes('成功添加')) {
        ElMessage.warning(errorMsg)
        // 部分成功时也重新加载
        loadClassDetail()
      } else {
        ElMessage.error(errorMsg)
      }
    } finally {
      addingStudent.value = false
    }
  }
}

// 移除学生
const handleRemoveStudent = async (student) => {
  try {
    await ElMessageBox.confirm(
      `确定要将学生 "${student.realName || student.username}" 从班级中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const classId = route.params.id
    const response = await api.delete(`/classes/${classId}/students/${student.id}`)
    if (response.data.code === 200) {
      ElMessage.success('学生已移除')
      // 重新加载班级详情
      loadClassDetail()
    } else {
      ElMessage.error(response.data.message || '移除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '移除失败')
    }
  }
}

// 打开添加学生对话框
const handleOpenAddStudentDialog = () => {
  showAddStudentDialog.value = true
  addStudentTab.value = 'byStudentId' // 默认显示学号添加
  addStudentForm.studentId = ''
  selectedStudentIds.value = []
  studentSearchKeyword.value = ''
}

// 返回
const handleBack = () => {
  router.push('/classes')
}

// 编辑
const handleEdit = () => {
  router.push(`/classes/${route.params.id}/edit`)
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

// 课程状态
const getCourseStatusType = (status) => {
  const map = {
    DRAFT: 'info',
    PUBLISHED: 'success',
    ARCHIVED: 'warning'
  }
  return map[status] || 'info'
}

const getCourseStatusText = (status) => {
  const map = {
    DRAFT: '草稿',
    PUBLISHED: '已发布',
    ARCHIVED: '已归档'
  }
  return map[status] || status
}

// 检查是否是当前教师的班级
const isTeacherClass = computed(() => {
  if (userStore.isAdmin()) {
    return true
  }
  if (userStore.isTeacher() && classInfo.value) {
    return classInfo.value.teacher && classInfo.value.teacher.id === userStore.user.id
  }
  return false
})

onMounted(() => {
  loadClassDetail()
})
</script>

<style scoped>
.class-detail {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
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

