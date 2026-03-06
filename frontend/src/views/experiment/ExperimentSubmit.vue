<template>
  <div class="experiment-submit">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>提交实验：{{ experiment?.title }}</span>
          <el-button @click="handleBack">返回</el-button>
        </div>
      </template>
      
      <div class="experiment-info" v-if="experiment">
        <h3>实验要求</h3>
        <div class="requirement">{{ experiment.requirement }}</div>
        
        <div class="test-cases" v-if="testCasesList.length > 0">
          <h3>测试用例</h3>
          <el-table :data="testCasesList" border size="small">
            <el-table-column type="index" label="序号" width="80" />
            <el-table-column prop="input" label="输入" />
            <el-table-column prop="expectedOutput" label="期望输出" />
          </el-table>
        </div>
      </div>
      
      <div class="code-editor">
        <h3>代码编辑器</h3>
        <div class="editor-toolbar">
          <el-select v-model="language" placeholder="选择编程语言" style="width: 200px">
            <el-option label="Java" value="java" />
            <el-option label="Python" value="python" />
            <el-option label="C++" value="cpp" />
            <el-option label="C" value="c" />
            <el-option label="JavaScript" value="javascript" />
            <el-option label="C#" value="csharp" />
            <el-option label="Go" value="go" />
            <el-option label="Rust" value="rust" />
          </el-select>
          
          <el-alert
            type="info"
            :closable="false"
            style="margin-top: 10px"
          >
            <template #title>
              <span style="font-size: 13px">
                🚀 已启用真实代码执行（Judge0），代码将真正编译和运行！
              </span>
            </template>
          </el-alert>
        </div>
        
        <el-input
          v-model="code"
          type="textarea"
          :rows="20"
          placeholder="请输入您的代码..."
          class="code-textarea"
        />
      </div>
      
      <div class="submit-section">
        <el-button type="primary" size="large" @click="handleSubmit" :loading="submitting">
          提交代码
        </el-button>
        <el-button type="success" size="large" @click="showAIHelper = true">
          <el-icon><ChatDotRound /></el-icon>
          AI助手
        </el-button>
        <el-button size="large" @click="handleReset">
          重置
        </el-button>
      </div>
      
      <!-- 最新提交结果 -->
      <div class="current-submission" v-if="currentSubmission">
        <h3>本次提交结果</h3>
        <el-card>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="提交时间">
              {{ formatDateTime(currentSubmission.submitTime) }}
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="getStatusType(currentSubmission.status)">
                {{ getStatusText(currentSubmission.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="编译结果" :span="2">
              <pre class="result-text">{{ currentSubmission.compileResult }}</pre>
            </el-descriptions-item>
            <el-descriptions-item label="执行结果" :span="2">
              <pre class="result-text">{{ currentSubmission.executionResult }}</pre>
            </el-descriptions-item>
            <el-descriptions-item label="测试结果" :span="2">
              <pre class="result-text">{{ currentSubmission.testResult }}</pre>
            </el-descriptions-item>
          </el-descriptions>
          
          <div class="action-buttons">
            <el-button type="primary" @click="handleContinueEdit">
              继续修改代码
            </el-button>
            <el-button @click="handleBackToDetail">
              返回实验详情
            </el-button>
          </div>
        </el-card>
      </div>
      
      <!-- 上次提交记录 -->
      <div class="history" v-if="mySubmission && !currentSubmission">
        <h3>上次提交记录</h3>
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
              <pre class="result-text">{{ mySubmission.compileResult }}</pre>
            </el-descriptions-item>
            <el-descriptions-item label="执行结果" :span="2">
              <pre class="result-text">{{ mySubmission.executionResult }}</pre>
            </el-descriptions-item>
            <el-descriptions-item label="测试结果" :span="2">
              <pre class="result-text">{{ mySubmission.testResult }}</pre>
            </el-descriptions-item>
          </el-descriptions>
          <el-button 
            type="text" 
            @click="loadPreviousCode"
            style="margin-top: 10px"
          >
            加载上次提交的代码
          </el-button>
        </el-card>
      </div>
    </el-card>
    
    <!-- AI助手 -->
    <AIHelper
      v-model="showAIHelper"
      type="experiment"
      :id="Number(route.params.id)"
      :currentContent="code"
      :errorMessage="getLatestError()"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound } from '@element-plus/icons-vue'
import api from '@/api'
import AIHelper from '@/components/AIHelper.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const experiment = ref(null)
const mySubmission = ref(null)
const currentSubmission = ref(null) // 当前提交结果
const code = ref('')
const language = ref('java')
const showAIHelper = ref(false)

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
  try {
    const response = await api.get(`/experiments/${route.params.id}/my-submission`)
    if (response.data.code === 200 && response.data.data) {
      mySubmission.value = response.data.data
    }
  } catch (error) {
    // 没有提交记录是正常的
  }
}

const loadPreviousCode = () => {
  if (mySubmission.value?.code) {
    code.value = mySubmission.value.code
    ElMessage.success('已加载上次提交的代码')
  }
}

const handleSubmit = async () => {
  if (!code.value.trim()) {
    ElMessage.warning('请输入代码')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      '确定要提交这份代码吗？提交后将开始编译和测试。',
      '确认提交',
      { type: 'warning' }
    )
    
    submitting.value = true
    const response = await api.post(`/experiments/${route.params.id}/submit`, {
      code: code.value,
      language: language.value
    })
    
    if (response.data.code === 200) {
      ElMessage.success('提交成功！')
      // 保存当前提交结果
      currentSubmission.value = response.data.data
      // 滚动到结果区域
      setTimeout(() => {
        const resultElement = document.querySelector('.current-submission')
        if (resultElement) {
          resultElement.scrollIntoView({ behavior: 'smooth', block: 'start' })
        }
      }, 100)
    } else {
      ElMessage.error(response.data.message || '提交失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('提交失败:', error)
      ElMessage.error(error.response?.data?.message || '提交失败')
    }
  } finally {
    submitting.value = false
  }
}

const handleReset = () => {
  code.value = ''
  ElMessage.info('已重置代码')
}

const handleBack = () => {
  router.push(`/experiments/${route.params.id}`)
}

const handleContinueEdit = () => {
  currentSubmission.value = null
  // 滚动到代码编辑器
  setTimeout(() => {
    const editorElement = document.querySelector('.code-editor')
    if (editorElement) {
      editorElement.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
  }, 100)
}

const handleBackToDetail = () => {
  router.push(`/experiments/${route.params.id}`)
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

// 获取最新的错误信息
const getLatestError = () => {
  const submission = currentSubmission.value || mySubmission.value
  if (!submission) return ''
  
  let errorMsg = ''
  if (submission.compileResult && submission.compileResult.includes('错误')) {
    errorMsg += '编译错误：' + submission.compileResult + '\n\n'
  }
  if (submission.executionResult && submission.executionResult.includes('错误')) {
    errorMsg += '执行错误：' + submission.executionResult + '\n\n'
  }
  if (submission.testResult && submission.testResult.includes('失败')) {
    errorMsg += '测试结果：' + submission.testResult
  }
  
  return errorMsg
}

onMounted(() => {
  loadExperiment()
  loadMySubmission()
})
</script>

<style scoped>
.experiment-submit {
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

.experiment-info {
  margin-bottom: 30px;
  padding: 20px;
  background-color: #f9fafb;
  border-radius: 8px;
}

.experiment-info h3 {
  margin-bottom: 15px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  border-bottom: 2px solid #409eff;
  padding-bottom: 10px;
}

.requirement {
  white-space: pre-wrap;
  line-height: 1.8;
  color: #606266;
  margin-bottom: 20px;
}

.test-cases {
  margin-top: 20px;
}

.code-editor {
  margin-bottom: 30px;
}

.code-editor h3 {
  margin-bottom: 15px;
  font-size: 16px;
  font-weight: 600;
}

.code-textarea :deep(textarea) {
  font-family: 'Courier New', Courier, monospace;
  font-size: 14px;
  line-height: 1.5;
}

.submit-section {
  text-align: center;
  margin: 30px 0;
}

.history {
  margin-top: 40px;
}

.history h3 {
  margin-bottom: 15px;
  font-size: 16px;
  font-weight: 600;
}

.current-submission {
  margin-top: 40px;
  padding: 20px;
  background-color: #f0f9ff;
  border-radius: 8px;
  border: 2px solid #409eff;
}

.current-submission h3 {
  margin-bottom: 15px;
  font-size: 18px;
  font-weight: 600;
  color: #409eff;
}

.action-buttons {
  margin-top: 20px;
  text-align: center;
}

.result-text {
  white-space: pre-wrap;
  font-family: monospace;
  font-size: 13px;
  line-height: 1.4;
  max-height: 200px;
  overflow-y: auto;
  margin: 0;
}
</style>
