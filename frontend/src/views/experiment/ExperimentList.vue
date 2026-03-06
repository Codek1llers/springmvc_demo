<template>
  <div class="experiment-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>实验列表</span>
          <el-button type="primary" @click="handleCreate" v-if="userStore.isTeacher()">
            创建实验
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
            <el-option label="进行中" value="ongoing" />
            <el-option label="已截止" value="expired" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="paginatedExperiments" v-loading="loading" style="width: 100%">
        <el-table-column prop="title" label="实验名称" />
        <el-table-column prop="course.name" label="课程" />
        <el-table-column prop="classEntity.name" label="班级" />
        <el-table-column label="创建时间">
          <template #default="scope">
            {{ formatDateTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="180">
          <template #default="scope">
            <span v-if="scope.row.deadline">
              {{ formatDateTime(scope.row.deadline) }}
            </span>
            <span v-else style="color: #999;">无限制</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="isExpired(scope.row)" type="info">已截止</el-tag>
            <el-tag v-else type="success">进行中</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="userStore.isStudent()" label="提交状态" width="120" align="center">
          <template #default="scope">
            <el-tag v-if="getSubmissionStatus(scope.row) === 'PASSED'" type="success">已通过</el-tag>
            <el-tag v-else-if="getSubmissionStatus(scope.row) === 'FAILED'" type="warning">未通过</el-tag>
            <el-tag v-else-if="getSubmissionStatus(scope.row)" type="info">已提交</el-tag>
            <el-tag v-else type="info" effect="plain">未提交</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" align="center">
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
                v-if="userStore.isStudent()"
                size="small"
                :icon="Upload"
                @click="handleSubmit(scope.row)"
                class="action-btn action-btn-submit"
              >
                提交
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
import { ref, reactive, computed, onMounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { View, Upload } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const allExperiments = ref([])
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
const paginatedExperiments = computed(() => {
  const start = (pagination.page - 1) * pagination.size
  const end = start + pagination.size
  return allExperiments.value.slice(start, end)
})

const loadCourses = async () => {
  try {
    const response = await api.get('/courses')
    if (response.data.code === 200) {
      courses.value = response.data.data || []
    }
  } catch (error) {
    console.error('加载课程列表失败:', error)
  }
}

const loadExperiments = async () => {
  loading.value = true
  try {
    const params = {}
    if (searchForm.value.courseId) {
      params.courseId = searchForm.value.courseId
    }
    if (searchForm.value.status) {
      params.status = searchForm.value.status
    }
    const response = await api.get('/experiments', { params })
    if (response.data.code === 200) {
      allExperiments.value = response.data.data || []
      pagination.total = allExperiments.value.length
    } else {
      ElMessage.error(response.data.message || '加载实验列表失败')
    }
  } catch (error) {
    console.error('加载实验列表失败:', error)
    ElMessage.error('加载实验列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadExperiments()
}

const handleReset = () => {
  searchForm.value.courseId = null
  searchForm.value.status = null
  pagination.page = 1
  loadExperiments()
}

const handleCreate = () => {
  router.push('/experiments/create')
}

const handleView = (row) => {
  router.push(`/experiments/${row.id}`)
}

const handleSubmit = (row) => {
  router.push(`/experiments/${row.id}/submit`)
}

// 判断实验是否已截止
const isExpired = (experiment) => {
  if (!experiment.deadline) {
    return false
  }
  return new Date(experiment.deadline) < new Date()
}

// 获取学生的提交状态
const getSubmissionStatus = (experiment) => {
  if (experiment.submissions && experiment.submissions.length > 0) {
    return experiment.submissions[0].status
  }
  return null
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

onMounted(() => {
  loadCourses()
  loadExperiments()
})

// 添加 onActivated 钩子，确保从其他页面返回时重新加载
onActivated(() => {
  loadExperiments()
})
</script>

<style scoped>
.experiment-list {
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
</style>
