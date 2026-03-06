<template>
  <div class="assignment-submit" v-loading="loading">
    <!-- 防作弊提示 -->
    <el-alert
      v-if="userStore.isStudent() && !existingSubmission"
      title="防作弊提示"
      type="warning"
      :closable="false"
      style="margin-bottom: 20px"
    >
      <template #default>
        <div style="line-height: 1.8">
          🚨 请注意：作业提交页面已启用防作弊监控<br />
          • 禁止复制作业要求和提交内容<br />
          • 检测到离开页面将记录警告，超过5次将自动提交<br />
          • 当前警告次数：<span style="color: #f56c6c; font-weight: bold">{{ blurWarningCount }}/5</span>
        </div>
      </template>
    </el-alert>
    
    <el-card v-if="assignment">
      <template #header>
        <div class="card-header">
          <span>提交作业：{{ assignment.title }}</span>
          <el-button @click="$router.back()">返回</el-button>
        </div>
      </template>

      <div class="assignment-info">
        <el-alert
          :title="deadlineAlert"
          :type="deadlineAlertType"
          :closable="false"
          style="margin-bottom: 20px"
        />
        
        <el-descriptions :column="2" border>
          <el-descriptions-item label="课程">
            {{ assignment.course?.name || '未知课程' }}
          </el-descriptions-item>
          <el-descriptions-item label="班级">
            {{ assignment.classEntity?.name || '未知班级' }}
          </el-descriptions-item>
          <el-descriptions-item label="截止时间">
            {{ formatDateTime(assignment.deadline) }}
          </el-descriptions-item>
          <el-descriptions-item label="剩余时间">
            <span :style="{ color: timeRemainingColor }">
              {{ timeRemaining }}
            </span>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="assignment-description">
        <h3>作业要求</h3>
        <div class="description-content" v-html="assignment.description"></div>
      </div>

      <div class="submit-form">
        <h3>提交内容</h3>
        <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
          <el-form-item label="提交内容" prop="content">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="12"
              placeholder="请输入作业内容（支持HTML格式，可使用&lt;p&gt;、&lt;br&gt;等标签）"
              show-word-limit
              maxlength="5000"
            />
            <div style="margin-top: 8px; color: #909399; font-size: 12px">
              提示：可以使用HTML标签格式化文本，如 &lt;p&gt;段落&lt;/p&gt;、&lt;br&gt;换行、&lt;strong&gt;加粗&lt;/strong&gt; 等
            </div>
          </el-form-item>

          <el-form-item label="附件">
            <el-upload
              ref="uploadRef"
              :action="uploadUrl"
              :headers="getUploadHeaders()"
              :file-list="fileList"
              :on-success="handleUploadSuccess"
              :on-error="handleUploadError"
              :on-remove="handleRemove"
              :before-upload="beforeUpload"
              multiple
              :limit="10"
            >
              <el-button type="primary">选择文件</el-button>
              <template #tip>
                <div class="el-upload__tip">
                  支持上传多个文件，单个文件不超过50MB，最多10个文件<br>
                  支持格式：文档(doc/docx/pdf/txt)、表格(xls/xlsx)、演示(ppt/pptx)、图片(jpg/png/gif)、压缩包(zip/rar)、代码文件等
                </div>
              </template>
            </el-upload>
            <div v-if="fileList.length > 0" style="margin-top: 10px">
              <div v-for="(file, index) in fileList" :key="index" style="margin: 5px 0">
                <el-link :href="file.url" target="_blank" type="primary">
                  {{ file.name }}
                </el-link>
                <el-button
                  type="danger"
                  link
                  size="small"
                  @click="handleRemove(file)"
                  style="margin-left: 10px"
                >
                  删除
                </el-button>
              </div>
            </div>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="handleSubmit" :loading="submitting">
              提交作业
            </el-button>
            <el-button type="success" @click="showAIHelper = true">
              <el-icon><ChatDotRound /></el-icon>
              AI助手
            </el-button>
            <el-button @click="$router.back()">取消</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 已提交记录 -->
      <div class="submission-history" v-if="existingSubmission">
        <h3>提交历史</h3>
        <el-card>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="提交时间">
              {{ formatDateTime(existingSubmission.submitTime) }}
            </el-descriptions-item>
            <el-descriptions-item label="提交内容">
              <div v-html="existingSubmission.content"></div>
            </el-descriptions-item>
            <el-descriptions-item label="附件" v-if="getAttachments(existingSubmission.attachments).length > 0">
              <div style="margin-top: 10px">
                <el-link
                  v-for="(url, index) in getAttachments(existingSubmission.attachments)"
                  :key="index"
                  :href="url"
                  target="_blank"
                  type="primary"
                  style="margin-right: 15px; margin-bottom: 10px; display: inline-block;"
                >
                  <el-icon><Document /></el-icon>
                  附件{{ index + 1 }}
                </el-link>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="getSubmissionStatusType(existingSubmission.status)">
                {{ getSubmissionStatusText(existingSubmission.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="得分" v-if="existingSubmission.score !== null">
              <span style="font-size: 18px; color: #409EFF; font-weight: bold">
                {{ existingSubmission.score }} 分
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="评语" v-if="existingSubmission.comment">
              {{ existingSubmission.comment }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </div>
    </el-card>
    
    <!-- AI助手 -->
    <AIHelper
      v-model="showAIHelper"
      type="assignment"
      :id="Number(route.params.id)"
      :currentContent="form.content"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, ChatDotRound } from '@element-plus/icons-vue'
import api from '@/api'
import AIHelper from '@/components/AIHelper.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const assignment = ref(null)
const existingSubmission = ref(null)
const formRef = ref()
const showAIHelper = ref(false)
const blurWarningCount = ref(0) // 离开页面警告次数
const lastWarningTime = ref(0) // 上次警告时间，用于防止误判
let timer = null

const form = reactive({
  content: '',
  attachments: '' // JSON格式存储附件URL列表
})

const fileList = ref([])
const uploadRef = ref()
const uploadUrl = `/api/assignments/upload`

const getUploadHeaders = () => {
  return {
    Authorization: `Bearer ${userStore.token || ''}`
  }
}

const rules = {
  content: [
    { required: true, message: '请输入提交内容', trigger: 'blur' }
  ]
}

const deadlineAlert = computed(() => {
  if (!assignment.value) return ''
  const now = new Date()
  const deadline = new Date(assignment.value.deadline)
  const diff = deadline - now
  
  if (diff <= 0) {
    return '作业已截止，无法提交'
  } else if (diff < 3600000) { // 1小时
    return '距离截止时间不足1小时，请尽快提交！'
  } else {
    return `距离截止时间还有 ${Math.floor(diff / 3600000)} 小时`
  }
})

const deadlineAlertType = computed(() => {
  if (!assignment.value) return 'info'
  const now = new Date()
  const deadline = new Date(assignment.value.deadline)
  const diff = deadline - now
  
  if (diff <= 0) {
    return 'error'
  } else if (diff < 3600000) {
    return 'warning'
  } else {
    return 'info'
  }
})

const timeRemaining = ref('计算中...')
const timeRemainingColor = ref('#409EFF')

const updateTimeRemaining = () => {
  if (!assignment.value) return
  
  const now = new Date()
  const deadline = new Date(assignment.value.deadline)
  const diff = deadline - now
  
  if (diff <= 0) {
    timeRemaining.value = '已截止'
    timeRemainingColor.value = '#F56C6C'
    return
  }
  
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  const hours = Math.floor((diff % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60))
  const minutes = Math.floor((diff % (1000 * 60 * 60)) / (1000 * 60))
  const seconds = Math.floor((diff % (1000 * 60)) / 1000)
  
  if (days > 0) {
    timeRemaining.value = `${days}天 ${hours}小时 ${minutes}分钟`
  } else if (hours > 0) {
    timeRemaining.value = `${hours}小时 ${minutes}分钟 ${seconds}秒`
    timeRemainingColor.value = '#E6A23C'
  } else {
    timeRemaining.value = `${minutes}分钟 ${seconds}秒`
    timeRemainingColor.value = '#F56C6C'
  }
}

const loadAssignment = async () => {
  loading.value = true
  try {
    const response = await api.get(`/assignments/${route.params.id}`)
    if (response.data.code === 200) {
      assignment.value = response.data.data
      
      // 检查是否已截止
      const now = new Date()
      const deadline = new Date(assignment.value.deadline)
      if (deadline <= now) {
        ElMessage.warning('作业已截止，无法提交')
        router.back()
        return
      }
      
      // 检查是否可以提交（未提交过或被退回）
      if (existingSubmission.value && existingSubmission.value.status !== 'REJECTED') {
        ElMessage.warning('您已提交过此作业，无法再次提交')
        router.back()
        return
      }
      
      updateTimeRemaining()
      // 每秒更新倒计时
      timer = setInterval(updateTimeRemaining, 1000)
    }
  } catch (error) {
    ElMessage.error('加载作业详情失败')
  } finally {
    loading.value = false
  }
}

const loadExistingSubmission = async () => {
  try {
    const response = await api.get(`/assignments/${route.params.id}/submissions`)
    if (response.data.code === 200) {
      const submissions = response.data.data || []
      existingSubmission.value = submissions.find(
        s => s.student?.id === userStore.user.id
      )
      if (existingSubmission.value) {
        console.log('加载已有提交:', existingSubmission.value)
        console.log('附件原始数据:', existingSubmission.value.attachments)
        
        form.content = existingSubmission.value.content || ''
        // 加载已有附件
        const attachments = getAttachments(existingSubmission.value.attachments)
        console.log('解析后的附件:', attachments)
        
        if (attachments.length > 0) {
          fileList.value = attachments.map((url, index) => {
            // 仏URL中提取文件名
            let fileName = `附件${index + 1}`
            if (url.startsWith('file:')) {
              fileName = url.replace('file:', '').split('/').pop() || fileName
            } else if (url.includes('/')) {
              fileName = url.split('/').pop() || fileName
            }
            return {
              name: fileName,
              url: url,
              status: 'success'
            }
          })
          form.attachments = existingSubmission.value.attachments
          console.log('设置后的fileList:', fileList.value)
        }
      } else {
        console.log('未找到已有提交')
      }
    }
  } catch (error) {
    console.error('加载已有提交失败:', error)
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
  if (!attachmentsJson) return []
  try {
    if (Array.isArray(attachmentsJson)) {
      return attachmentsJson
    }
    if (typeof attachmentsJson === 'string') {
      return JSON.parse(attachmentsJson)
    }
    return []
  } catch (e) {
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
    SUBMITTED: '已提交',
    GRADED: '已批改',
    REJECTED: '已退回'
  }
  return map[status] || status
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return

    // 检查是否已截止
    const now = new Date()
    const deadline = new Date(assignment.value.deadline)
    if (deadline <= now) {
      ElMessage.error('作业已截止，无法提交')
      return
    }
    
    // 检查是否可以提交（已提交且未被退回，不能再次提交）
    if (existingSubmission.value && existingSubmission.value.status !== 'REJECTED') {
      ElMessage.error('您已提交过此作业，无法再次提交')
      return
    }

    try {
      await ElMessageBox.confirm(
        '确定要提交作业吗？提交后将无法修改。',
        '确认提交',
        {
          type: 'warning',
          confirmButtonText: '确定提交',
          cancelButtonText: '取消'
        }
      )
    } catch {
      return
    }

    submitting.value = true
    try {
      // 准备附件URL列表（只取成功上传的文件）
      console.log('当前fileList:', fileList.value)
      
      const attachmentUrls = fileList.value
        .filter(f => f.status === 'success' || f.url)
        .map(file => {
          if (file.url) return file.url
          if (file.response?.code === 200) return file.response.data
          if (file.response?.data?.code === 200) return file.response.data.data
          if (file.response?.data) return file.response.data
          return null
        })
        .filter(Boolean)
      
      console.log('附件URL列表:', attachmentUrls)
      
      const attachmentsJson = attachmentUrls.length > 0 ? JSON.stringify(attachmentUrls) : null
      console.log('附件JSON字符串:', attachmentsJson)
      
      const submissionData = {
        student: { id: userStore.user.id },
        content: form.content,
        attachments: attachmentsJson
      }
      
      console.log('提交数据:', submissionData)

      const response = await api.post(`/assignments/${route.params.id}/submit`, submissionData)
      if (response.data.code === 200) {
        ElMessage.success('提交成功')
        router.push(`/assignments/${route.params.id}`)
      } else {
        ElMessage.error(response.data.message || '提交失败')
      }
    } catch (error) {
      console.error('提交失败:', error)
      ElMessage.error(error.response?.data?.message || '提交失败')
    } finally {
      submitting.value = false
    }
  })
}

// 文件上传相关方法
const beforeUpload = (file) => {
  // 检查文件大小
  const isValidSize = file.size / 1024 / 1024 < 50
  if (!isValidSize) {
    ElMessage.error('文件大小不能超过50MB')
    return false
  }
  
  // 检查文件格式（支持常见格式）
  const allowedExtensions = [
    // 文档
    'doc', 'docx', 'pdf', 'txt', 'rtf', 'odt',
    // 表格
    'xls', 'xlsx', 'csv', 'ods',
    // 演示文稿
    'ppt', 'pptx', 'odp',
    // 图片
    'jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg',
    // 压缩文件
    'zip', 'rar', '7z', 'tar', 'gz',
    // 代码文件
    'java', 'py', 'cpp', 'c', 'js', 'html', 'css', 'xml', 'json',
    // 其他
    'mp4', 'avi', 'mov', 'wmv', 'flv', 'mp3', 'wav', 'wma'
  ]
  
  const fileName = file.name.toLowerCase()
  const extension = fileName.substring(fileName.lastIndexOf('.') + 1)
  
  if (!extension || !allowedExtensions.includes(extension)) {
    ElMessage.error(`不支持的文件格式: .${extension}，请上传常见格式的文件`)
    return false
  }
  
  return true
}

const handleUploadSuccess = (response, file, fileListFromUpload) => {
  console.log('=== 文件上传成功回调 ===')
  console.log('response:', response)
  console.log('file:', file)
  console.log('fileListFromUpload:', fileListFromUpload)
  
  try {
    // 处理不同的响应格式
    let fileUrl = null
    
    // 情况1: 直接是ApiResponse格式 {code: 200, data: "url"}
    if (response && response.code === 200) {
      fileUrl = response.data
      console.log('解析方式1: ApiResponse格式, URL:', fileUrl)
    }
    // 情况2: 嵌套的ApiResponse {data: {code: 200, data: "url"}}
    else if (response && response.data) {
      if (response.data.code === 200) {
        fileUrl = response.data.data
        console.log('解析方式2: 嵌套ApiResponse, URL:', fileUrl)
      } else if (typeof response.data === 'string') {
        fileUrl = response.data
        console.log('解析方式3: 字符串, URL:', fileUrl)
      }
    }
    // 情况3: 直接是字符串
    else if (typeof response === 'string') {
      fileUrl = response
      console.log('解析方式4: 直接字符串, URL:', fileUrl)
    }
    
    console.log('最终解析的URL:', fileUrl)
    
    if (fileUrl) {
      file.url = fileUrl
      file.status = 'success'
      // 同步更新fileList（关键！）
      fileList.value = fileListFromUpload
      console.log('更新后的fileList:', fileList.value)
      // 更新附件列表
      updateAttachmentList()
      ElMessage.success('文件上传成功')
    } else {
      console.warn('无法解析文件URL，使用临时标识')
      // 如果无法解析URL，使用文件名作为标识
      file.url = 'file:' + file.name
      file.status = 'success'
      fileList.value = fileListFromUpload
      updateAttachmentList()
      ElMessage.success('文件已选择')
    }
  } catch (error) {
    console.error('处理上传响应失败:', error)
    file.url = 'file:' + file.name
    file.status = 'success'
    fileList.value = fileListFromUpload
    updateAttachmentList()
    ElMessage.success('文件已选择')
  }
}

const updateAttachmentList = () => {
  console.log('=== 更新附件列表 ===')
  console.log('fileList.value:', fileList.value)
  
  const attachmentUrls = fileList.value
    .filter(f => f.status === 'success')
    .map(f => {
      console.log('处理文件:', f.name, ', URL:', f.url, ', response:', f.response)
      if (f.url) return f.url
      if (f.response?.code === 200) return f.response.data
      if (f.response?.data?.code === 200) return f.response.data.data
      if (f.response?.data) return f.response.data
      return null
    })
    .filter(Boolean)
  
  console.log('attachmentUrls:', attachmentUrls)
  
  form.attachments = attachmentUrls.length > 0 ? JSON.stringify(attachmentUrls) : ''
  console.log('form.attachments:', form.attachments)
}

const handleUploadError = (error, file, fileList) => {
  // 如果文件已经在fileList中，可能是上传成功但响应解析失败
  // 检查是否真的失败
  if (file && file.status === 'success') {
    // 上传成功但可能响应解析有问题，不显示错误
    return
  }
  ElMessage.error('文件上传失败: ' + (error?.message || error || '未知错误'))
}

const handleRemove = (file) => {
  const index = fileList.value.findIndex(f => f.uid === file.uid || f.url === file.url || f.name === file.name)
  if (index > -1) {
    fileList.value.splice(index, 1)
    updateAttachmentList()
  }
}

onMounted(() => {
  loadAssignment()
  loadExistingSubmission()
  
  // 仅对学生启用防作弊监控
  if (userStore.isStudent() && !existingSubmission.value) {
    setupAntiCheating()
  }
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
  }
  // 清理防作弊监听
  cleanupAntiCheating()
})

// 防作弊功能
const setupAntiCheating = () => {
  // 1. 禁止复制
  document.addEventListener('copy', handleCopy)
  document.addEventListener('cut', handleCut)
  
  // 2. 监听页面失去焦点（离开页面）
  window.addEventListener('blur', handleWindowBlur)
  document.addEventListener('visibilitychange', handleVisibilityChange)
}

const cleanupAntiCheating = () => {
  document.removeEventListener('copy', handleCopy)
  document.removeEventListener('cut', handleCut)
  window.removeEventListener('blur', handleWindowBlur)
  document.removeEventListener('visibilitychange', handleVisibilityChange)
}

const handleCopy = (e) => {
  e.preventDefault()
  ElMessage.warning('为防止作弊，禁止复制内容！')
}

const handleCut = (e) => {
  e.preventDefault()
  ElMessage.warning('为防止作弊，禁止剪切内容！')
}

const handleWindowBlur = () => {
  // 窗口失去焦点，可能是切换到其他窗口
  recordWarning('检测到您离开了作业页面（切换窗口）')
}

const handleVisibilityChange = () => {
  if (document.hidden) {
    // 页面被隐藏，可能是切换标签页
    recordWarning('检测到您离开了作业页面（切换标签页）')
  }
}

const recordWarning = async (reason) => {
  // 防止过快连续触发（在500ms内的重复事件忽略）
  const now = Date.now()
  if (now - lastWarningTime.value < 500) {
    return
  }
  lastWarningTime.value = now
  
  blurWarningCount.value++
  
  ElMessage.warning({
    message: `${reason}！警告次数：${blurWarningCount.value}/5`,
    duration: 3000
  })
  
  // 超过5次自动提交
  if (blurWarningCount.value >= 5) {
    // 移除监听，避免重复触发
    cleanupAntiCheating()
    
    ElMessageBox.alert(
      '您已经离开页面超过5次，系统将自动为您提交作业。',
      '自动提交',
      {
        type: 'error',
        confirmButtonText: '确定',
        showClose: false,
        closeOnClickModal: false,
        closeOnPressEscape: false,
        callback: () => {
          // 自动提交
          autoSubmit()
        }
      }
    )
  }
}

const autoSubmit = async () => {
  // 移除表单验证，允许空内容提交
  if (!form.content || form.content.trim() === '') {
    // 如果内容为空，使用默认提示文本
    form.content = '[因违规操作被系统自动提交，未填写作业内容]'
  }
  
  submitting.value = true
  try {
    const attachmentUrls = fileList.value
      .filter(f => f.status === 'success' || f.url)
      .map(file => {
        if (file.url) return file.url
        if (file.response?.code === 200) return file.response.data
        if (file.response?.data?.code === 200) return file.response.data.data
        if (file.response?.data) return file.response.data
        return null
      })
      .filter(Boolean)
    
    const attachmentsJson = attachmentUrls.length > 0 ? JSON.stringify(attachmentUrls) : null
    
    const submissionData = {
      student: { id: userStore.user.id },
      content: form.content + '\n\n[系统自动提交：检测到过多次离开页面]',
      attachments: attachmentsJson
    }
    
    const response = await api.post(`/assignments/${route.params.id}/submit`, submissionData)
    if (response.data.code === 200) {
      ElMessage.success('已自动提交作业')
      router.push(`/assignments/${route.params.id}`)
    } else {
      ElMessage.error(response.data.message || '自动提交失败')
      router.push('/assignments')
    }
  } catch (error) {
    console.error('自动提交失败:', error)
    ElMessage.error('自动提交失败')
    router.push('/assignments')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.assignment-submit {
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

.assignment-info {
  margin-bottom: 30px;
}

.assignment-description {
  margin: 30px 0;
  padding: 20px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.assignment-description h3 {
  margin-bottom: 15px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  padding-bottom: 10px;
  border-bottom: 2px solid #409eff;
}

.description-content {
  padding: 20px;
  background-color: #f9fafb;
  border-radius: 6px;
  min-height: 100px;
  line-height: 1.8;
  color: #606266;
}

.submit-form {
  margin-top: 30px;
  padding: 20px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.submit-form h3 {
  margin-bottom: 20px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  padding-bottom: 10px;
  border-bottom: 2px solid #67c23a;
}


.submission-history {
  margin-top: 30px;
  padding: 20px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.submission-history h3 {
  margin-bottom: 20px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  padding-bottom: 10px;
  border-bottom: 2px solid #e6a23c;
}

:deep(.el-alert) {
  border-radius: 6px;
}
</style>
