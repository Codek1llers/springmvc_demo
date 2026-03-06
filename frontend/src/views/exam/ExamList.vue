<template>
  <div class="exam-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>考试列表</span>
          <el-button type="primary" @click="handleCreate" v-if="userStore.isTeacher()">
            创建考试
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
            <el-option label="已结束" value="ENDED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="paginatedExams" style="width: 100%" v-loading="loading">
        <el-table-column prop="name" label="考试名称" />
        <el-table-column prop="course.name" label="课程" />
        <el-table-column prop="duration" label="时长(分钟)" />
        <el-table-column label="开始时间">
          <template #default="scope">
            {{ formatDateTime(scope.row.startTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280">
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
                v-if="userStore.isTeacher()"
                size="small"
                :icon="DataAnalysis"
                @click="handleResults(scope.row)"
                class="action-btn action-btn-result"
              >
                结果分析
              </el-button>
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
import { View, DataAnalysis } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const allExams = ref([])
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
const paginatedExams = computed(() => {
  const start = (pagination.page - 1) * pagination.size
  const end = start + pagination.size
  return allExams.value.slice(start, end)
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

const loadExams = async () => {
  loading.value = true
  try {
    const params = {}
    if (searchForm.value.courseId) {
      params.courseId = searchForm.value.courseId
    }
    if (searchForm.value.status) {
      params.status = searchForm.value.status
    }
    const response = await api.get('/exams', { params })
    if (response.data.code === 200) {
      allExams.value = response.data.data || []
      pagination.total = allExams.value.length
      // 前端动态计算考试状态
      if (Array.isArray(allExams.value) && allExams.value.length > 0) {
        const now = new Date()
        allExams.value.forEach(exam => {
          if (exam && exam.startTime && exam.endTime) {
            const startTime = new Date(exam.startTime)
            const endTime = new Date(exam.endTime)
            
            if (now < startTime) {
              exam.status = 'NOT_STARTED'
            } else if (now >= startTime && now <= endTime) {
              exam.status = 'IN_PROGRESS'
            } else {
              exam.status = 'ENDED'
            }
          }
        })
      }
    }
  } catch (error) {
    console.error('加载考试列表失败:', error)
    ElMessage.error('加载考试列表失败: ' + (error.message || ''))
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadExams()
}

const handleReset = () => {
  searchForm.value.courseId = null
  searchForm.value.status = null
  pagination.page = 1
  loadExams()
}

const handleCreate = () => {
  router.push('/exams/create')
}

const handleView = (row) => {
  router.push(`/exams/${row.id}`)
}

const handleResults = (row) => {
  router.push(`/exams/${row.id}/results`)
}

// 分页处理
const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
}

const handlePageChange = (page) => {
  pagination.page = page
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

onMounted(() => {
  loadCourses()
  loadExams()
})
</script>

<style scoped>
.exam-list {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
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

.action-btn-result {
  color: #409eff;
  border-color: #409eff;
  background: #ecf5ff;
}

.action-btn-result:hover {
  background: #409eff;
  color: #ffffff;
  border-color: #409eff;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(64, 158, 255, 0.3);
}
</style>
