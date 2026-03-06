<template>
  <div class="user-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>用户管理</span>
          <el-button type="primary" @click="handleBatchImport" v-if="userStore.isTeacher() || userStore.isAdmin()">
            批量导入学生
          </el-button>
        </div>
      </template>
      
      <!-- 搜索栏 -->
      <el-form :inline="true" class="search-form">
        <el-form-item label="角色">
          <el-select v-model="searchForm.role" placeholder="请选择角色" clearable style="width: 150px">
            <el-option label="全部" value="" />
            <el-option label="管理员" value="ADMIN" v-if="userStore.isAdmin()" />
            <el-option label="教师" value="TEACHER" />
            <el-option label="学生" value="STUDENT" />
          </el-select>
        </el-form-item>
        <el-form-item label="用户名">
          <el-input v-model="searchForm.username" placeholder="请输入用户名" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="searchForm.lockedOnly">仅显示锁定用户</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 用户表格 -->
      <el-table :data="users" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" width="140" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="role" label="角色" width="100">
          <template #default="scope">
            <el-tag :type="getRoleType(scope.row.role)">
              {{ getRoleText(scope.row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <!-- 工号/学号 合并显示 -->
        <el-table-column label="工号/学号" width="140">
          <template #default="scope">
            <span v-if="scope.row.teacherId || scope.row.studentId">
              {{ scope.row.teacherId || scope.row.studentId }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <!-- 账户状态 -->
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.locked" type="danger">已锁定</el-tag>
            <el-tag v-else type="success">正常</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="320" fixed="right" align="center">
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
                v-if="!scope.row.locked && userStore.isAdmin() && scope.row.id !== userStore.user?.id"
                size="small"
                :icon="Lock"
                @click="handleLock(scope.row)"
                class="action-btn action-btn-lock"
              >
                锁定
              </el-button>
              <el-button 
                v-if="scope.row.locked && userStore.isAdmin()"
                size="small"
                :icon="Unlock"
                @click="handleUnlock(scope.row)"
                class="action-btn action-btn-unlock"
              >
                解锁
              </el-button>
              <el-button 
                v-if="canDelete(scope.row)"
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
      <div class="pagination">
        <el-pagination
          v-model="pagination.page"
          :page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <!-- 用户详情对话框 -->
    <el-dialog v-model="dialogVisible" title="用户详情" width="600px">
      <el-descriptions :column="2" border v-if="currentUser">
        <el-descriptions-item label="用户名">{{ currentUser.username }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag :type="getRoleType(currentUser.role)">
            {{ getRoleText(currentUser.role) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="账户状态">
          <el-tag v-if="currentUser.locked" type="danger">已锁定</el-tag>
          <el-tag v-else type="success">正常</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="真实姓名">{{ currentUser.realName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ currentUser.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ currentUser.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="工号" v-if="currentUser.teacherId">{{ currentUser.teacherId }}</el-descriptions-item>
        <el-descriptions-item label="学号" v-if="currentUser.studentId">{{ currentUser.studentId }}</el-descriptions-item>
        <el-descriptions-item label="锁定时间" v-if="currentUser.locked && currentUser.lockedTime">
          {{ formatDate(currentUser.lockedTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="锁定原因" v-if="currentUser.locked && currentUser.lockReason" :span="2">
          {{ currentUser.lockReason }}
        </el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ formatDate(currentUser.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ formatDate(currentUser.updateTime) }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { View, Delete, Lock, Unlock } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()

const userStore = useUserStore()
const loading = ref(false)
const users = ref([])
const dialogVisible = ref(false)
const currentUser = ref(null)

const searchForm = reactive({
  role: '',
  username: '',
  lockedOnly: false
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 根据角色显示不同的列
const showTeacherId = computed(() => {
  return userStore.isAdmin() || userStore.isTeacher()
})

const showStudentId = computed(() => {
  return userStore.isAdmin() || userStore.isTeacher()
})

// 加载用户列表
const loadUsers = async () => {
  loading.value = true
  try {
    const params = {}
    
    if (searchForm.role) {
      params.role = searchForm.role
    }
    
    if (searchForm.username) {
      params.username = searchForm.username
    }
    
    if (searchForm.lockedOnly) {
      params.locked = true
    }
    
    const response = await api.get('/users', { params })
    if (response.data.code === 200) {
      let allUsers = response.data.data || []
      
      // 教师不能看到管理员
      if (userStore.isTeacher() && !userStore.isAdmin()) {
        allUsers = allUsers.filter(user => user.role !== 'ADMIN')
      }
      
      // 前端分页（如果后端不支持分页）
      const start = (pagination.page - 1) * pagination.size
      const end = start + pagination.size
      users.value = allUsers.slice(start, end)
      pagination.total = allUsers.length
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载用户列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  loadUsers()
}

// 重置
const handleReset = () => {
  searchForm.role = ''
  searchForm.username = ''
  searchForm.lockedOnly = false
  handleSearch()
}

// 查看详情
const handleView = (row) => {
  currentUser.value = row
  dialogVisible.value = true
}

// 解锁用户
const handleUnlock = async (row) => {
  try {
    // 获取重置后的默认密码提示
    let passwordHint = ''
    if (row.role === 'TEACHER' && row.teacherId) {
      passwordHint = `工号: ${row.teacherId}`
    } else if (row.role === 'STUDENT' && row.studentId) {
      passwordHint = `学号: ${row.studentId}`
    } else {
      passwordHint = `用户名: ${row.username}`
    }
    
    await ElMessageBox.confirm(
      `确定要解锁用户 "${row.username}" 吗？解锁后密码将被重置为：${passwordHint}`,
      '确认解锁并重置密码',
      {
        type: 'warning',
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        dangerouslyUseHTMLString: false
      }
    )
    
    const response = await api.put(`/users/${row.id}/unlock`)
    if (response.data.code === 200) {
      ElMessage.success('解锁成功，密码已重置为' + passwordHint)
      loadUsers()
    } else {
      ElMessage.error(response.data.message || '解锁失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '解锁失败')
    }
  }
}

// 锁定用户
const handleLock = async (row) => {
  try {
    const { value: reason } = await ElMessageBox.prompt(
      `确定要锁定用户 "${row.username}" 吗？请输入锁定原因：`,
      '确认锁定',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputPlaceholder: '请输入锁定原因（选填）',
        inputPattern: /.*/,
        inputValidator: () => true
      }
    )
    
    const response = await api.put(`/users/${row.id}/lock`, {
      reason: reason || '管理员锁定'
    })
    
    if (response.data.code === 200) {
      ElMessage.success('锁定成功')
      loadUsers()
    } else {
      ElMessage.error(response.data.message || '锁定失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '锁定失败')
    }
  }
}

// 删除
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除用户 "${row.username}" 吗？此操作不可恢复！`,
      '警告',
      {
        type: 'warning',
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      }
    )
    
    const response = await api.delete(`/users/${row.id}`)
    if (response.data.code === 200) {
      ElMessage.success('删除成功')
      loadUsers()
    } else {
      ElMessage.error(response.data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '删除失败')
    }
  }
}

// 批量导入
const handleBatchImport = () => {
  router.push('/batch-import')
}

// 权限判断
const canDelete = (row) => {
  // 不能删除自己
  if (row.id === userStore.user?.id) return false
  // 管理员可以删除所有用户
  // 教师可以删除学生
  if (userStore.isAdmin()) return true
  if (userStore.isTeacher() && row.role === 'STUDENT') return true
  return false
}

// 分页处理
const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
  loadUsers()
}

const handlePageChange = (page) => {
  pagination.page = page
  loadUsers()
}

// 工具函数
const getRoleType = (role) => {
  const map = {
    ADMIN: 'danger',
    TEACHER: 'warning',
    STUDENT: 'success'
  }
  return map[role] || 'info'
}

const getRoleText = (role) => {
  const map = {
    ADMIN: '管理员',
    TEACHER: '教师',
    STUDENT: '学生'
  }
  return map[role] || role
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
  loadUsers()
})
</script>

<style scoped>
.user-list {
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

/* 修复固定列样式，让操作栏更明显 */
:deep(.el-table__fixed-right) {
  background-color: #fff;
  box-shadow: -2px 0 8px rgba(0, 0, 0, 0.1);
}

:deep(.el-table__fixed-right-patch) {
  background-color: #fff;
}

/* 操作列单元格样式 */
:deep(.el-table__fixed-right .el-table__cell) {
  background-color: #fff !important;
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

.action-btn-unlock {
  color: #67c23a;
  border-color: #67c23a;
  background: #f0f9ff;
}

.action-btn-unlock:hover {
  background: #67c23a;
  color: #ffffff;
  border-color: #67c23a;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(103, 194, 58, 0.3);
}

.action-btn-lock {
  color: #e6a23c;
  border-color: #e6a23c;
  background: #fdf6ec;
}

.action-btn-lock:hover {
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

