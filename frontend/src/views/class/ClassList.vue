<template>
  <div class="class-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>班级列表</span>
          <el-button type="primary" @click="handleCreate" v-if="userStore.isTeacher()">
            创建班级
          </el-button>
        </div>
      </template>
      <el-form :inline="true" class="search-form">
        <el-form-item label="年级">
          <el-input 
            v-model="searchForm.grade" 
            placeholder="请输入年级（支持模糊搜索）" 
            clearable 
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="专业">
          <el-input 
            v-model="searchForm.major" 
            placeholder="请输入专业（支持模糊搜索，如：计算机）" 
            clearable 
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      
      <!-- 按年级分组展示 -->
      <div v-if="groupedClasses.length > 0" v-loading="loading">
        <div v-for="group in groupedClasses" :key="group.grade" class="grade-group">
          <el-divider>
            <el-tag type="info" size="large">{{ group.grade || '未设置年级' }}</el-tag>
          </el-divider>
          <el-table :data="group.classes" style="width: 100%" :key="group.grade">
            <el-table-column prop="name" label="班级名称" width="200" />
            <el-table-column prop="major" label="专业" width="150" />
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
            <el-table-column label="成立时间" width="180">
              <template #default="scope">
                {{ formatDate(scope.row.createTime) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280" fixed="right">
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
                    v-if="userStore.isTeacher() && isTeacherClass(scope.row)"
                    size="small"
                    :icon="Edit"
                    @click="handleEdit(scope.row)"
                    class="action-btn action-btn-edit"
                  >
                    编辑
                  </el-button>
                  <el-button 
                    v-if="userStore.isTeacher() && isTeacherClass(scope.row)"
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
        </div>
      </div>
      <el-empty v-else-if="!loading" description="暂无班级数据" />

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
import { View, Edit, Delete } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const allClasses = ref([])
const loading = ref(false)
const searchForm = ref({
  grade: '',
  major: ''
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 当前页的班级数据
const paginatedClasses = computed(() => {
  const start = (pagination.page - 1) * pagination.size
  const end = start + pagination.size
  return allClasses.value.slice(start, end)
})

// 按年级分组（对分页后的数据进行分组）
const groupedClasses = computed(() => {
  const groups = {}
  paginatedClasses.value.forEach(cls => {
    const grade = cls.grade || '未设置年级'
    if (!groups[grade]) {
      groups[grade] = {
        grade: grade,
        classes: []
      }
    }
    groups[grade].classes.push(cls)
  })
  // 转换为数组并排序
  return Object.values(groups).sort((a, b) => {
    if (a.grade === '未设置年级') return 1
    if (b.grade === '未设置年级') return -1
    return b.grade.localeCompare(a.grade) // 降序排列
  })
})

const loadClasses = async () => {
  loading.value = true
  try {
    const params = {}
    // 支持模糊搜索
    if (searchForm.value.grade && searchForm.value.grade.trim()) {
      params.grade = searchForm.value.grade.trim()
    }
    if (searchForm.value.major && searchForm.value.major.trim()) {
      params.major = searchForm.value.major.trim()
    }
    const response = await api.get('/classes', { params })
    if (response.data.code === 200) {
      // 过滤掉没有班级名称或专业的班级
      allClasses.value = (response.data.data || []).filter(cls => 
        cls.name && cls.name.trim() && cls.major && cls.major.trim()
      )
      pagination.total = allClasses.value.length
    }
  } catch (error) {
    ElMessage.error('加载班级列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadClasses()
}

const handleReset = () => {
  searchForm.value.grade = ''
  searchForm.value.major = ''
  pagination.page = 1
  loadClasses()
}

const handleCreate = () => {
  router.push('/classes/create')
}

const handleView = (row) => {
  router.push(`/classes/${row.id}`)
}

const handleEdit = (row) => {
  router.push(`/classes/${row.id}/edit`)
}

const handleDelete = async (row) => {
  try {
    // 先获取删除影响信息
    const infoRes = await api.get(`/classes/${row.id}/delete-info`)
    if (infoRes.data.code !== 200) {
      ElMessage.error(infoRes.data.message || '获取班级信息失败')
      return
    }
    
    const deleteInfo = infoRes.data.data
    const studentCount = deleteInfo.studentCount || 0
    const courseCount = deleteInfo.courseCount || 0
    
    let message = `确定要删除班级 "${row.name}" 吗？\n\n`
    
    if (studentCount > 0 || courseCount > 0) {
      message += '⚠️ 删除影响范围:\n'
      if (studentCount > 0) {
        message += `• 将解除 ${studentCount} 名学生与该班级的关系\n`
      }
      if (courseCount > 0) {
        message += `• 将解除 ${courseCount} 门课程与该班级的关联\n`
      }
      message += '\n此操作不可恢复，请谨慎操作！'
      
      // 需要强制删除
      await ElMessageBox.confirm(message, '确认强制删除', {
        confirmButtonText: '强制删除',
        cancelButtonText: '取消',
        type: 'warning',
        dangerouslyUseHTMLString: false
      })
      
      const response = await api.delete(`/classes/${row.id}?force=true`)
      if (response.data.code === 200) {
        ElMessage.success('删除成功，已解除所有关联关系')
        loadClasses()
      } else {
        ElMessage.error(response.data.message || '删除失败')
      }
    } else {
      message += '该班级暂无学生和课程关联。\n\n此操作不可恢复！'
      
      // 普通删除
      await ElMessageBox.confirm(message, '确认删除', {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
        dangerouslyUseHTMLString: false
      })
      
      const response = await api.delete(`/classes/${row.id}`)
      if (response.data.code === 200) {
        ElMessage.success('删除成功')
        loadClasses()
      } else {
        ElMessage.error(response.data.message || '删除失败')
      }
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '删除失败')
    }
  }
}

// 检查是否是当前教师的班级
const isTeacherClass = (classRow) => {
  if (userStore.isAdmin()) {
    return true
  }
  if (userStore.isTeacher()) {
    return classRow.teacher && classRow.teacher.id === userStore.user.id
  }
  return false
}

// 分页处理
const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
}

const handlePageChange = (page) => {
  pagination.page = page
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
  loadClasses()
})
</script>

<style scoped>
.class-list {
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

.grade-group {
  margin-bottom: 30px;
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
