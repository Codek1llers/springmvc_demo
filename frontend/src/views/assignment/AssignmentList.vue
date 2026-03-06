<template>
  <div class="assignment-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>作业列表</span>
          <el-button 
            type="primary" 
            @click="handleCreate" 
            v-if="userStore.isTeacher()"
          >
            <el-icon><Plus /></el-icon>
            创建作业
          </el-button>
        </div>
      </template>
      <el-form :inline="true" class="search-form">
        <el-form-item label="课程">
          <el-select v-model="searchForm.courseId" placeholder="请选择课程" clearable style="width: 200px">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="请选择状态" clearable style="width: 150px">
            <el-option label="未开始" value="NOT_STARTED" />
            <el-option label="进行中" value="IN_PROGRESS" />
            <el-option label="已截止" value="ENDED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-table 
        :data="paginatedAssignments" 
        style="width: 100%"
        v-loading="loading"
        :empty-text="loading ? '加载中...' : '暂无作业数据'"
      >
        <el-table-column prop="title" label="作业名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="course.name" label="课程" min-width="150" />
        <el-table-column prop="classEntity.name" label="班级" min-width="150" />
        <el-table-column label="发布者" min-width="120">
          <template #default="scope">
            {{ scope.row.teacher?.realName || scope.row.teacher?.username || '未知' }}
          </template>
        </el-table-column>
        <el-table-column prop="deadline" label="截止时间" min-width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.deadline) }}
          </template>
        </el-table-column>
        <el-table-column label="提交情况" min-width="120" v-if="userStore.isTeacher()">
          <template #default="scope">
            <span>{{ scope.row.submittedCount || 0 }} / {{ scope.row.totalStudents || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)" size="small">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="scope">
            <div class="action-buttons">
              <el-button 
                size="small"
                :icon="View"
                @click="handleView(scope.row)"
                class="action-btn action-btn-view"
              >
                查看
              </el-button>
              <el-button 
                v-if="userStore.isStudent() && canSubmit(scope.row) && !scope.row.hasSubmitted"
                size="small"
                :icon="Upload"
                @click="handleSubmit(scope.row)"
                class="action-btn action-btn-submit"
              >
                提交
              </el-button>
              <el-tag 
                v-if="userStore.isStudent() && scope.row.hasSubmitted && scope.row.submissionStatus === 'SUBMITTED'"
                type="success"
                size="small"
                class="submitted-tag"
              >
                已提交
              </el-tag>
              <el-tag 
                v-if="userStore.isStudent() && scope.row.hasSubmitted && scope.row.submissionStatus === 'GRADED'"
                type="info"
                size="small"
                class="submitted-tag"
              >
                已批改
              </el-tag>
              <el-tag 
                v-if="userStore.isStudent() && scope.row.submissionStatus === 'REJECTED'"
                type="warning"
                size="small"
                class="submitted-tag"
              >
                已退回
              </el-tag>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination" v-if="pagination.total > 0">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { Plus, View, Upload } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const allAssignments = ref([])
const courses = ref([])
const loading = ref(false)
const searchForm = ref({
  courseId: null,
  status: null
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 分页后的数据
const paginatedAssignments = computed(() => {
  const start = (pagination.page - 1) * pagination.size
  const end = start + pagination.size
  return allAssignments.value.slice(start, end)
})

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

const loadAssignments = async () => {
  loading.value = true
  try {
    const params = {}
    if (searchForm.value.courseId) {
      params.courseId = searchForm.value.courseId
    }
    if (searchForm.value.status) {
      params.status = searchForm.value.status
    }
    const response = await api.get('/assignments', { params })
    if (response.data.code === 200) {
      allAssignments.value = response.data.data || []
      pagination.total = allAssignments.value.length
      
      // 前端动态计算作业状态
      const now = new Date()
      for (const assignment of allAssignments.value) {
        const deadline = new Date(assignment.deadline)
        
        if (now > deadline) {
          assignment.status = 'ENDED'
        } else if (assignment.createTime && new Date(assignment.createTime) < now) {
          assignment.status = 'IN_PROGRESS'
        } else {
          assignment.status = 'NOT_STARTED'
        }
        
        // 加载提交统计（教师视角）
        if (userStore.isTeacher()) {
          try {
            const submissionsRes = await api.get(`/assignments/${assignment.id}/submissions`)
            if (submissionsRes.data.code === 200) {
              assignment.submittedCount = submissionsRes.data.data?.length || 0
            }
            
            // 获取班级总人数
            if (assignment.classEntity?.id) {
              const classRes = await api.get(`/classes/${assignment.classEntity.id}`)
              if (classRes.data.code === 200) {
                assignment.totalStudents = classRes.data.data?.students?.length || 0
              }
            }
          } catch (error) {
            console.error('加载提交统计失败:', error)
          }
        }
        
        // 检查学生是否已提交（学生视角）
        if (userStore.isStudent()) {
          try {
            const submissionsRes = await api.get(`/assignments/${assignment.id}/submissions`)
            if (submissionsRes.data.code === 200) {
              const submissions = submissionsRes.data.data || []
              const mySubmission = submissions.find(
                s => s.student?.id === userStore.user.id
              )
              
              // 检查提交状态：只有已提交或已批改才显示"已提交"，已退回则可以重新提交
              if (mySubmission) {
                assignment.hasSubmitted = mySubmission.status === 'SUBMITTED' || mySubmission.status === 'GRADED'
                assignment.submissionStatus = mySubmission.status // 记录详细状态
              } else {
                assignment.hasSubmitted = false
                assignment.submissionStatus = null
              }
            }
          } catch (error) {
            console.error('检查提交状态失败:', error)
          }
        }
      }
    }
  } catch (error) {
    console.error('加载作业列表失败:', error)
    ElMessage.error('加载作业列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadAssignments()
}

const handleReset = () => {
  searchForm.value.courseId = null
  searchForm.value.status = null
  pagination.page = 1
  loadAssignments()
}

const handleCreate = () => {
  router.push('/assignments/create')
}

const handleView = (row) => {
  router.push(`/assignments/${row.id}`)
}

const handleGrade = (row) => {
  router.push(`/assignments/${row.id}`)
}

const handleSubmit = (row) => {
  router.push(`/assignments/${row.id}/submit`)
}

const canSubmit = (assignment) => {
  if (!assignment) return false
  const now = new Date()
  const deadline = new Date(assignment.deadline)
  return deadline > now
}

// 分页处理
const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
}

const handlePageChange = (page) => {
  pagination.page = page
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  const date = new Date(dateTime)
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
    ENDED: '已截止'
  }
  return map[status] || status
}

onMounted(() => {
  loadCourses()
  loadAssignments()
})
</script>

<style scoped>
.assignment-list {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 20px;
  background-color: #f5f7fa;
  padding: 20px;
  border-radius: 4px;
}

:deep(.el-table) {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

:deep(.el-table th) {
  background-color: #fafafa;
  font-weight: 600;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

/* 操作按钮样式 */
.action-buttons {
  display: flex;
  gap: 4px;
  flex-wrap: nowrap;
  align-items: center;
  justify-content: center;
}

.action-btn {
  border: 1px solid;
  font-size: 12px;
  padding: 4px 8px;
  transition: all 0.3s ease;
  white-space: nowrap;
}

.action-btn-view {
  color: #2d8659;
  border-color: #2d8659;
  background: #f0f9f5;
}

.action-btn-view:hover {
  background: #2d8659;
  color: #ffffff;
  border-color: #2d8659;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(45, 134, 89, 0.3);
}

.action-btn-submit {
  color: #409eff;
  border-color: #409eff;
  background: #ecf5ff;
}

.action-btn-submit:hover {
  background: #409eff;
  color: #ffffff;
  border-color: #409eff;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(64, 158, 255, 0.3);
}

.submitted-tag {
  padding: 6px 12px;
  font-size: 13px;
}
</style>
