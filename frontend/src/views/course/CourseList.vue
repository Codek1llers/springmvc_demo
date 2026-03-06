<template>
  <div class="course-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ userStore.isStudent() ? '我的课程' : '课程列表' }}</span>
          <el-button type="primary" @click="handleCreate" v-if="userStore.isTeacher()">
            创建课程
          </el-button>
        </div>
      </template>
      <el-form :inline="true" class="search-form">
        <el-form-item label="课程名称">
          <el-input v-model="searchForm.name" placeholder="请输入课程名称" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="paginatedCourses" style="width: 100%" v-loading="loading">
        <el-table-column prop="name" label="课程名称" />
        <el-table-column prop="teacher.realName" label="授课教师" />
        <el-table-column prop="status" label="状态">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间">
          <template #default="scope">
            {{ formatDate(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="360">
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
                size="small"
                :icon="FolderOpened"
                @click="handleResources(scope.row)"
                class="action-btn action-btn-resource"
              >
                资源管理
              </el-button>
              <el-button 
                v-if="userStore.isTeacher()"
                size="small"
                :icon="Edit"
                @click="handleEdit(scope.row)"
                class="action-btn action-btn-edit"
              >
                编辑
              </el-button>
              <el-button 
                v-if="userStore.isTeacher()"
                size="small"
                :icon="Delete"
                @click="handleDelete(scope.row)"
                class="action-btn action-btn-delete"
              >
                删除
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { View, Edit, Delete, FolderOpened } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const allCourses = ref([])
const loading = ref(false)
const searchForm = ref({ name: '' })

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 分页后的数据
const paginatedCourses = computed(() => {
  const start = (pagination.page - 1) * pagination.size
  const end = start + pagination.size
  return allCourses.value.slice(start, end)
})

const loadCourses = async () => {
  loading.value = true
  try {
    const params = {}
    // 学生不需要传递任何参数，后端会自动返回学生的课程
    if (userStore.isTeacher()) {
      if (searchForm.value.name) {
        params.name = searchForm.value.name
      }
      params.teacherId = userStore.user.id
    } else if (userStore.isAdmin() && searchForm.value.name) {
      params.name = searchForm.value.name
    }
    
    const response = await api.get('/courses', { params })
    if (response.data.code === 200) {
      allCourses.value = response.data.data || []
      pagination.total = allCourses.value.length
    }
  } catch (error) {
    console.error('加载课程列表失败:', error)
    ElMessage.error('加载课程列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadCourses()
}

const handleReset = () => {
  searchForm.value.name = ''
  pagination.page = 1
  loadCourses()
}

const handleCreate = () => {
  router.push('/courses/create')
}

const handleView = (row) => {
  router.push(`/courses/${row.id}`)
}

const handleResources = (row) => {
  router.push(`/courses/${row.id}/resources`)
}

const handleEdit = (row) => {
  router.push(`/courses/${row.id}?edit=true`)
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该课程吗？', '提示', {
      type: 'warning'
    })
    const response = await api.delete(`/courses/${row.id}`)
    console.log('删除响应:', response)
    if (response.data.code === 200) {
      ElMessage.success('删除成功')
      loadCourses()
    } else {
      ElMessage.error(response.data.message || '删除失败')
    }
  } catch (error) {
    console.error('删除错误:', error)
    if (error !== 'cancel') {
      const errorMessage = error.response?.data?.message || error.message || '删除失败'
      ElMessage.error(errorMessage)
    }
  }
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

onMounted(() => {
  loadCourses()
})
</script>

<style scoped>
.course-list {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 20px;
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

.action-btn-resource {
  color: #409eff;
  border-color: #409eff;
  background: #ecf5ff;
}

.action-btn-resource:hover {
  background: #409eff;
  color: #ffffff;
  border-color: #409eff;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(64, 158, 255, 0.3);
}

.action-btn-edit {
  color: #e6a23c;
  border-color: #e6a23c;
  background: #fdf6ec;
}

.action-btn-edit:hover {
  background: #e6a23c;
  color: #ffffff;
  border-color: #e6a23c;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(230, 162, 60, 0.3);
}

.action-btn-delete {
  color: #f56c6c;
  border-color: #f56c6c;
  background: #fef0f0;
}

.action-btn-delete:hover {
  background: #f56c6c;
  color: #ffffff;
  border-color: #f56c6c;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(245, 108, 108, 0.3);
}
</style>
