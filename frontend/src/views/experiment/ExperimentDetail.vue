<template>
  <div class="experiment-detail">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>{{ experiment?.title || '实验详情' }}</span>
          <div v-if="userStore.isTeacher()">
            <el-button type="primary" @click="handleEdit">编辑</el-button>
            <el-button type="danger" @click="handleDelete">删除</el-button>
          </div>
        </div>
      </template>
      
      <el-descriptions :column="2" border v-if="experiment">
        <el-descriptions-item label="实验名称" :span="2">
          {{ experiment.title }}
        </el-descriptions-item>
        <el-descriptions-item label="所属课程">
          {{ experiment.course?.name || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="所属班级">
          {{ experiment.classEntity?.name || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">
          {{ formatDateTime(experiment.createTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="更新时间">
          {{ formatDateTime(experiment.updateTime) }}
        </el-descriptions-item>
      </el-descriptions>
      
      <div class="section" v-if="experiment">
        <h3>实验描述</h3>
        <div class="content">{{ experiment.description || '暂无描述' }}</div>
      </div>
      
      <div class="section" v-if="experiment">
        <h3>实验要求</h3>
        <div class="content" style="white-space: pre-wrap;">{{ experiment.requirement || '暂无要求' }}</div>
      </div>
      
      <div class="section" v-if="experiment && experiment.testCases">
        <h3>测试用例</h3>
        <el-table :data="testCasesList" border style="margin-top: 10px">
          <el-table-column type="index" label="序号" width="80" />
          <el-table-column prop="input" label="输入" />
          <el-table-column prop="expectedOutput" label="期望输出" />
        </el-table>
      </div>
      
      <!-- 学生视角：提交按钮和我的提交 -->
      <div class="student-section" v-if="userStore.isStudent()">
        <el-button type="primary" size="large" @click="handleSubmitCode">
          {{ mySubmission ? '重新提交代码' : '提交代码' }}
        </el-button>
        
        <div class="my-submission" v-if="mySubmission">
          <h3>我的提交</h3>
          <el-card>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="提交时间">
                {{ formatDateTime(mySubmission.submitTime) }}
              </el-descriptions-item>
              <el-descriptions-item label="状态">
                <el-tag :type="getStatusType(mySubmission.status)">
                  {{ getStatusText(mySubmission.status) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="编译结果" :span="2">
                <div class="result-text">{{ mySubmission.compileResult || '-' }}</div>
              </el-descriptions-item>
              <el-descriptions-item label="执行结果" :span="2">
                <div class="result-text">{{ mySubmission.executionResult || '-' }}</div>
              </el-descriptions-item>
              <el-descriptions-item label="测试结果" :span="2">
                <div class="result-text">{{ mySubmission.testResult || '-' }}</div>
              </el-descriptions-item>
            </el-descriptions>
          </el-card>
        </div>
      </div>
      
      <!-- 教师视角：查看所有提交 -->
      <div class="submissions-section" v-if="userStore.isTeacher()">
        <h3>学生提交列表</h3>
        <el-table :data="submissions" border style="margin-top: 10px">
          <el-table-column prop="student.realName" label="学生姓名" />
          <el-table-column prop="student.studentId" label="学号" />
          <el-table-column prop="submitTime" label="提交时间">
            <template #default="scope">
              {{ formatDateTime(scope.row.submitTime) }}
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="120">
            <template #default="scope">
              <el-tag :type="getStatusType(scope.row.status)">
                {{ getStatusText(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100">
            <template #default="scope">
              <el-button 
                size="small"
                :icon="View"
                @click="viewSubmission(scope.row)"
                class="action-btn action-btn-view"
              >
                查看
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
    
    <!-- 查看提交详情对话框 -->
    <el-dialog
      v-model="showSubmissionDialog"
      title="提交详情"
      width="70%"
    >
      <div v-if="currentSubmission">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="学生">
            {{ currentSubmission.student?.realName }}
          </el-descriptions-item>
          <el-descriptions-item label="提交时间">
            {{ formatDateTime(currentSubmission.submitTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="状态" :span="2">
            <el-tag :type="getStatusType(currentSubmission.status)">
              {{ getStatusText(currentSubmission.status) }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
        
        <h4 style="margin-top: 20px;">提交代码</h4>
        <pre class="code-block">{{ currentSubmission.code }}</pre>
        
        <h4>编译结果</h4>
        <pre class="result-block">{{ currentSubmission.compileResult }}</pre>
        
        <h4>执行结果</h4>
        <pre class="result-block">{{ currentSubmission.executionResult }}</pre>
        
        <h4>测试结果</h4>
        <pre class="result-block">{{ currentSubmission.testResult }}</pre>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { View } from '@element-plus/icons-vue'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const experiment = ref(null)
const mySubmission = ref(null)
const submissions = ref([])
const showSubmissionDialog = ref(false)
const currentSubmission = ref(null)

const testCasesList = computed(() => {
  if (!experiment.value?.testCases) return []
  try {
    return JSON.parse(experiment.value.testCases)
  } catch (e) {
    return []
  }
})

const loadExperiment = async () => {
  loading.value = true
  try {
    const response = await api.get(`/experiments/${route.params.id}`)
    if (response.data.code === 200) {
      experiment.value = response.data.data
    }
  } catch (error) {
    ElMessage.error('加载实验详情失败')
  } finally {
    loading.value = false
  }
}

const loadMySubmission = async () => {
  if (!userStore.isStudent()) return
  
  try {
    const response = await api.get(`/experiments/${route.params.id}/my-submission`)
    if (response.data.code === 200) {
      mySubmission.value = response.data.data
    }
  } catch (error) {
    // 忽略错误
  }
}

const loadSubmissions = async () => {
  if (!userStore.isTeacher()) return
  
  try {
    const response = await api.get(`/experiments/${route.params.id}/submissions`)
    if (response.data.code === 200) {
      submissions.value = response.data.data
    }
  } catch (error) {
    ElMessage.error('加载提交列表失败')
  }
}

const handleEdit = () => {
  router.push(`/experiments/${route.params.id}/edit`)
}

const handleDelete = async () => {
  try {
    await ElMessageBox.confirm('确定要删除这个实验吗？', '确认删除', {
      type: 'warning'
    })
    
    const response = await api.delete(`/experiments/${route.params.id}`)
    if (response.data.code === 200) {
      ElMessage.success('删除成功')
      router.push('/experiments')
    } else {
      ElMessage.error(response.data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleSubmitCode = () => {
  router.push(`/experiments/${route.params.id}/submit`)
}

const viewSubmission = (submission) => {
  currentSubmission.value = submission
  showSubmissionDialog.value = true
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  return new Date(dateTime).toLocaleString('zh-CN')
}

const getStatusType = (status) => {
  const typeMap = {
    'SUBMITTED': 'info',
    'COMPILING': 'warning',
    'COMPILE_ERROR': 'danger',
    'EXECUTING': 'warning',
    'EXECUTION_ERROR': 'danger',
    'TESTING': 'warning',
    'PASSED': 'success',
    'FAILED': 'danger'
  }
  return typeMap[status] || 'info'
}

const getStatusText = (status) => {
  const textMap = {
    'SUBMITTED': '已提交',
    'COMPILING': '编译中',
    'COMPILE_ERROR': '编译错误',
    'EXECUTING': '执行中',
    'EXECUTION_ERROR': '执行错误',
    'TESTING': '测试中',
    'PASSED': '通过',
    'FAILED': '未通过'
  }
  return textMap[status] || status
}

onMounted(() => {
  loadExperiment()
  loadMySubmission()
  loadSubmissions()
})
</script>

<style scoped>
.experiment-detail {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.section {
  margin-top: 30px;
  padding: 20px;
  background-color: #f9fafb;
  border-radius: 8px;
}

.section h3 {
  margin-bottom: 15px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  border-bottom: 2px solid #409eff;
  padding-bottom: 10px;
}

.content {
  line-height: 1.8;
  color: #606266;
}

.student-section {
  margin-top: 30px;
  text-align: center;
}

.my-submission {
  margin-top: 30px;
  text-align: left;
}

.my-submission h3 {
  margin-bottom: 15px;
  font-size: 16px;
  font-weight: 600;
}

.result-text {
  white-space: pre-wrap;
  font-family: monospace;
}

.submissions-section {
  margin-top: 30px;
}

.submissions-section h3 {
  margin-bottom: 15px;
  font-size: 16px;
  font-weight: 600;
}

.code-block,
.result-block {
  padding: 15px;
  background-color: #f5f7fa;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow-x: auto;
  font-family: monospace;
  font-size: 14px;
  line-height: 1.5;
  margin-top: 10px;
  margin-bottom: 20px;
}

/* 操作按钮样式 */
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
</style>
