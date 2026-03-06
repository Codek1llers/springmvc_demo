<template>
  <div class="assignment-grade" v-loading="loading">
    <el-card v-if="submission">
      <template #header>
        <div class="card-header">
          <span>批改作业</span>
          <el-button @click="$router.back()">返回</el-button>
        </div>
      </template>

      <div class="student-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="学生姓名">
            {{ submission.student?.realName || submission.student?.username }}
          </el-descriptions-item>
          <el-descriptions-item label="学号">
            {{ submission.student?.studentId || submission.student?.username || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="提交时间">
            {{ formatDateTime(submission.submitTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="getSubmissionStatusType(submission.status)">
              {{ getSubmissionStatusText(submission.status) }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="assignment-info" v-if="assignment">
        <h3>作业要求</h3>
        <div class="description-content" v-html="assignment.description"></div>
      </div>

      <div class="submission-content">
        <h3>学生提交内容</h3>
        <div class="content-display" v-html="submission.content || '无内容'"></div>
        <div style="margin-top: 20px; padding: 15px; background-color: #f5f7fa; border-radius: 6px;">
          <h4 style="margin-bottom: 10px; color: #303133;">附件：</h4>
          <div v-if="getAttachments(submission.attachments).length > 0" style="margin-top: 10px">
            <div
              v-for="(url, index) in getAttachments(submission.attachments)"
              :key="index"
              style="margin-bottom: 10px; padding: 8px; background-color: #fff; border-radius: 4px; border: 1px solid #dcdfe6;"
            >
              <el-link
                :href="getAttachmentUrl(url)"
                target="_blank"
                type="primary"
                style="display: flex; align-items: center;"
              >
                <el-icon style="margin-right: 5px;"><Document /></el-icon>
                <span>{{ getFileName(url, index) }}</span>
              </el-link>
            </div>
          </div>
          <div v-else style="color: #909399; padding: 10px;">
            无附件
          </div>
        </div>
      </div>

      <div class="grade-form">
        <h3>评分</h3>
        <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
          <el-form-item label="得分" prop="score">
            <el-input-number
              v-model="form.score"
              :min="0"
              :max="100"
              :precision="0"
              placeholder="请输入得分（0-100分）"
              style="width: 200px"
            />
            <span style="margin-left: 10px; color: #909399">满分：100分</span>
          </el-form-item>

          <el-form-item label="评语" prop="comment">
            <el-input
              v-model="form.comment"
              type="textarea"
              :rows="6"
              placeholder="请输入评语（可选）"
            />
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="handleSubmit" :loading="submitting">
              提交批改
            </el-button>
            <el-button type="warning" @click="handleReject" :loading="rejecting">
              退回
            </el-button>
            <el-button @click="$router.back()">取消</el-button>
          </el-form-item>
        </el-form>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document } from '@element-plus/icons-vue'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const rejecting = ref(false)
const assignment = ref(null)
const submission = ref(null)
const formRef = ref()

const form = reactive({
  score: null,
  comment: ''
})

const rules = {
  score: [
    { required: true, message: '请输入得分', trigger: 'blur' },
    { type: 'number', min: 0, max: 100, message: '得分必须在0-100之间', trigger: 'blur' }
  ]
}

const loadSubmission = async () => {
  loading.value = true
  try {
    // 如果有submissionId，直接加载该提交
    if (route.params.submissionId) {
      const response = await api.get(`/assignments/${route.params.id}/submissions`)
      if (response.data.code === 200) {
        const submissions = response.data.data || []
        submission.value = submissions.find(s => s.id === parseInt(route.params.submissionId))
      }
    } else {
      // 否则加载第一个未批改的提交
      const response = await api.get(`/assignments/${route.params.id}/submissions`)
      if (response.data.code === 200) {
        const submissions = response.data.data || []
        submission.value = submissions.find(s => s.status !== 'GRADED') || submissions[0]
      }
    }

    if (submission.value) {
      form.score = submission.value.score
      form.comment = submission.value.comment || ''
      // 调试：打印附件信息
      console.log('提交记录附件:', submission.value.attachments)
      const attachments = getAttachments(submission.value.attachments)
      console.log('解析后的附件:', attachments)
      if (attachments.length === 0 && submission.value.attachments) {
        console.warn('附件数据存在但解析失败:', submission.value.attachments)
      }
      loadAssignment()
    } else {
      ElMessage.warning('未找到提交记录')
      router.back()
    }
  } catch (error) {
    ElMessage.error('加载提交记录失败')
  } finally {
    loading.value = false
  }
}

const loadAssignment = async () => {
  try {
    const response = await api.get(`/assignments/${route.params.id}`)
    if (response.data.code === 200) {
      assignment.value = response.data.data
    }
  } catch (error) {
    // 忽略错误
  }
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  const date = new Date(dateTime)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}

const getAttachments = (attachmentsJson) => {
  console.log('=== 解析附件数据 ===')
  console.log('原始附件数据:', attachmentsJson)
  
  if (!attachmentsJson) {
    console.log('附件数据为null')
    return []
  }
  try {
    // 如果已经是数组，直接返回
    if (Array.isArray(attachmentsJson)) {
      console.log('是数组格式:', attachmentsJson)
      return attachmentsJson
    }
    // 如果是字符串，尝试解析
    if (typeof attachmentsJson === 'string') {
      const parsed = JSON.parse(attachmentsJson)
      console.log('解析后JSON:', parsed)
      return Array.isArray(parsed) ? parsed : []
    }
    return []
  } catch (e) {
    console.error('解析附件失败:', e, attachmentsJson)
    return []
  }
}

const getSubmissionStatusType = (status) => {
  const map = {
    SUBMITTED: 'info',
    GRADED: 'success',
    REJECTED: 'warning'
  }
  return map[status] || 'info'
}

const getSubmissionStatusText = (status) => {
  const map = {
    SUBMITTED: '待批改',
    GRADED: '已批改',
    REJECTED: '已退回'
  }
  return map[status] || status
}

const getFileName = (url, index) => {
  console.log('提取文件名, URL:', url)
  
  if (!url) return `附件${index + 1}`
  
  // 处理 file: 前缀的情况
  if (url.startsWith('file:')) {
    const path = url.replace('file:', '')
    console.log('移除file:前缀后:', path)
    // 从路径中提取文件名
    const fileName = path.split('/').pop()
    console.log('提取的文件名:', fileName)
    return fileName || `附件${index + 1}`
  }
  
  // 处理常规URL
  if (url.includes('/')) {
    const fileName = url.split('/').pop()
    return fileName || `附件${index + 1}`
  }
  
  return `附件${index + 1}`
}

// 将相对路径转换为完整URL
const getAttachmentUrl = (url) => {
  console.log('转换附件URL:', url)
  
  if (!url) return '#'
  
  // 如果已经是完整URL（http或https），直接返回
  if (url.startsWith('http://') || url.startsWith('https://')) {
    console.log('已经是完整URL')
    return url
  }
  
  // 处理 file: 前缀的情况
  if (url.startsWith('file:')) {
    const path = url.replace('file:', '')
    // 仏assignments/xxx.png 转换为 /api/assignments/files/xxx.png
    const filename = path.split('/').pop()
    const fullUrl = `/api/assignments/files/${filename}`
    console.log('转换后的URL:', fullUrl)
    return fullUrl
  }
  
  // 其他情况，也当作相对路径处理
  const fullUrl = `/api/assignments/files/${url}`
  console.log('相对路径转换:', fullUrl)
  return fullUrl
}

const handleReject = async () => {
  try {
    const { value: reason } = await ElMessageBox.prompt(
      '请输入退回原因（可选）',
      '退回作业',
      {
        confirmButtonText: '确定退回',
        cancelButtonText: '取消',
        inputType: 'textarea',
        inputPlaceholder: '请输入退回原因，学生可以看到此原因'
      }
    ).catch(() => ({ value: null }))
    
    rejecting.value = true
    try {
      const params = reason ? { reason } : {}
      const response = await api.put(
        `/assignments/submissions/${submission.value.id}/reject`,
        null,
        { params }
      )
      
      if (response.data.code === 200) {
        ElMessage.success('已退回，学生可以重新提交')
        router.push(`/assignments/${route.params.id}`)
      } else {
        ElMessage.error(response.data.message || '退回失败')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '退回失败')
    } finally {
      rejecting.value = false
    }
  } catch (error) {
    // 用户取消
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return

    submitting.value = true
    try {
      const gradeData = {
        score: form.score,
        comment: form.comment
      }

      const response = await api.put(
        `/assignments/submissions/${submission.value.id}/grade`,
        gradeData
      )
      
      if (response.data.code === 200) {
        ElMessage.success('批改成功')
        router.push(`/assignments/${route.params.id}`)
      } else {
        ElMessage.error(response.data.message || '批改失败')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '批改失败')
    } finally {
      submitting.value = false
    }
  })
}

onMounted(() => {
  loadSubmission()
})
</script>

<style scoped>
.assignment-grade {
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

:deep(.el-card__header) {
  background-color: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
}

.student-info {
  margin-bottom: 30px;
}

.assignment-info,
.submission-content,
.grade-form {
  margin-top: 30px;
  padding: 20px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.assignment-info h3,
.submission-content h3,
.grade-form h3 {
  margin-bottom: 20px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  padding-bottom: 10px;
  border-bottom: 2px solid #409eff;
}

.submission-content h3 {
  border-bottom-color: #67c23a;
}

.grade-form h3 {
  border-bottom-color: #e6a23c;
}

.description-content,
.content-display {
  padding: 20px;
  background-color: #f9fafb;
  border-radius: 6px;
  min-height: 100px;
  line-height: 1.8;
  color: #606266;
}

.content-display {
  background-color: #fff;
  border: 1px solid #dcdfe6;
}

:deep(.el-descriptions__label) {
  font-weight: 600;
  color: #606266;
}

:deep(.el-input-number) {
  width: 200px;
}
</style>
