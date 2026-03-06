<template>
  <div class="question-list">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="header-title">题库管理</span>
          <div>
            <el-button type="success" icon="Upload" @click="$router.push('/questions/import')" v-if="userStore.isTeacher()">
              批量导入
            </el-button>
            <el-button type="primary" icon="Plus" @click="handleCreate" v-if="userStore.isTeacher()">
              添加题目
            </el-button>
          </div>
        </div>
      </template>

      <!-- 搜索表单 -->
      <el-form :inline="true" class="search-form">
        <el-form-item label="课程">
          <el-select 
            v-model="searchForm.courseId" 
            placeholder="请选择课程" 
            clearable 
            filterable
            style="width: 220px"
          >
            <el-option 
              v-for="course in courses" 
              :key="course.id" 
              :label="course.name" 
              :value="course.id" 
            />
          </el-select>
        </el-form-item>
        <el-form-item label="题型">
          <el-select 
            v-model="searchForm.type" 
            placeholder="请选择题型" 
            clearable
            style="width: 180px"
          >
            <el-option label="单选题" value="SINGLE_CHOICE" />
            <el-option label="多选题" value="MULTIPLE_CHOICE" />
            <el-option label="判断题" value="TRUE_FALSE" />
            <el-option label="填空题" value="FILL_BLANK" />
            <el-option label="简答题" value="SHORT_ANSWER" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select 
            v-model="searchForm.difficulty" 
            placeholder="请选择难度" 
            clearable
            style="width: 150px"
          >
            <el-option label="简单" value="EASY" />
            <el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">搜索</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 题目列表 -->
      <el-table 
        :data="paginatedQuestions" 
        v-loading="loading"
        style="width: 100%"
        stripe
        class="question-table"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="content" label="题干" min-width="300" show-overflow-tooltip />
        <el-table-column prop="type" label="题型" width="120">
          <template #default="scope">
            <el-tag>{{ getTypeText(scope.row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="100">
          <template #default="scope">
            <el-tag :type="getDifficultyType(scope.row.difficulty)">
              {{ getDifficultyText(scope.row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="course.name" label="所属课程" width="150" show-overflow-tooltip />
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

      <!-- 空状态 -->
      <el-empty v-if="!loading && allQuestions.length === 0" description="暂无题目数据" />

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

    <!-- 题目表单对话框 -->
    <QuestionForm
      v-model="formVisible"
      :question-data="currentQuestion"
      @success="handleFormSuccess"
    />

    <!-- 题目详情对话框 -->
    <QuestionDetail
      v-model="detailVisible"
      :question-id="currentQuestionId"
      @edit="handleEditFromDetail"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { View, Edit, Delete } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import api from '@/api'
import QuestionForm from './QuestionForm.vue'
import QuestionDetail from './QuestionDetail.vue'

const userStore = useUserStore()

const allQuestions = ref([])
const courses = ref([])
const loading = ref(false)
const formVisible = ref(false)
const detailVisible = ref(false)
const currentQuestion = ref(null)
const currentQuestionId = ref(null)

const searchForm = ref({
  courseId: null,
  type: null,
  difficulty: null
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 分页后的数据
const paginatedQuestions = computed(() => {
  const start = (pagination.page - 1) * pagination.size
  const end = start + pagination.size
  return allQuestions.value.slice(start, end)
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

const loadQuestions = async () => {
  try {
    loading.value = true
    const params = {}
    if (searchForm.value.courseId) {
      params.courseId = searchForm.value.courseId
    }
    if (searchForm.value.type) {
      params.type = searchForm.value.type
    }
    if (searchForm.value.difficulty) {
      params.difficulty = searchForm.value.difficulty
    }
    const response = await api.get('/questions', { params })
    if (response.data.code === 200) {
      allQuestions.value = response.data.data || []
      pagination.total = allQuestions.value.length
    }
  } catch (error) {
    ElMessage.error('加载题目列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadQuestions()
}

const handleReset = () => {
  searchForm.value = {
    courseId: null,
    type: null,
    difficulty: null
  }
  pagination.page = 1
  loadQuestions()
}

const handleCreate = () => {
  currentQuestion.value = null
  formVisible.value = true
}

const handleView = (row) => {
  currentQuestionId.value = row.id
  detailVisible.value = true
}

const handleEdit = (row) => {
  currentQuestion.value = row
  formVisible.value = true
}

const handleEditFromDetail = (question) => {
  currentQuestion.value = question
  formVisible.value = true
}

const handleFormSuccess = () => {
  loadQuestions()
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该题目吗？', '提示', {
      type: 'warning'
    })
    await api.delete(`/questions/${row.id}`)
    ElMessage.success('删除成功')
    loadQuestions()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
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

const getTypeText = (type) => {
  const map = {
    SINGLE_CHOICE: '单选题',
    MULTIPLE_CHOICE: '多选题',
    TRUE_FALSE: '判断题',
    FILL_BLANK: '填空题',
    SHORT_ANSWER: '简答题'
  }
  return map[type] || type
}

const getDifficultyType = (difficulty) => {
  const map = {
    EASY: 'success',
    MEDIUM: 'warning',
    HARD: 'danger'
  }
  return map[difficulty] || 'info'
}

const getDifficultyText = (difficulty) => {
  const map = {
    EASY: '简单',
    MEDIUM: '中等',
    HARD: '困难'
  }
  return map[difficulty] || difficulty
}

onMounted(() => {
  loadCourses()
  loadQuestions()
})
</script>

<style scoped>
.question-list {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.search-form {
  margin-bottom: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
}

.question-table {
  margin-top: 20px;
}

:deep(.el-table__header) {
  background: #f5f7fa;
}

:deep(.el-table th) {
  background: #f5f7fa !important;
  color: #606266;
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
