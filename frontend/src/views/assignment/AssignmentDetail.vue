<template>
  <div class="assignment-detail" v-loading="loading">
    <el-card v-if="assignment">
      <template #header>
        <div class="card-header">
          <span>{{ assignment.title }}</span>
          <div>
            <el-button @click="$router.back()">返回</el-button>
            <el-button 
              type="primary" 
              @click="handleSubmit" 
              v-if="userStore.isStudent() && canSubmit"
            >
              提交作业
            </el-button>
            <el-button 
              type="success" 
              @click="showAuthDialog = true"
              v-if="userStore.isTeacher() && isAssignmentOwner"
            >
              授权批改
            </el-button>
          </div>
        </div>
      </template>

      <div class="assignment-info">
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
          <el-descriptions-item label="状态">
            <el-tag :type="getStatusType(assignment.status)">
              {{ getStatusText(assignment.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="发布者">
            {{ assignment.teacher?.realName || assignment.teacher?.username || '未知' }}
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">
            {{ formatDateTime(assignment.createTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="提交人数" v-if="userStore.isTeacher()">
            {{ submissions.length }} / {{ totalStudents }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="assignment-description">
        <h3>作业要求</h3>
        <div class="description-content" v-html="assignment.description"></div>
      </div>

      <!-- 学生视角：我的提交 -->
      <div class="my-submission" v-if="userStore.isStudent()">
        <h3>我的提交</h3>
        <el-card v-if="mySubmission" shadow="hover">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="提交时间">
              {{ formatDateTime(mySubmission.submitTime) }}
            </el-descriptions-item>
            <el-descriptions-item label="提交内容">
              <div class="submission-content-display" v-html="mySubmission.content"></div>
            </el-descriptions-item>
            <el-descriptions-item label="附件" v-if="getSubmissionAttachments(mySubmission.attachments).length > 0">
              <div style="margin-top: 10px">
                <div
                  v-for="(url, index) in getSubmissionAttachments(mySubmission.attachments)"
                  :key="index"
                  style="margin-bottom: 10px; padding: 8px; background-color: #f5f7fa; border-radius: 4px; border: 1px solid #dcdfe6;"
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
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag 
                :type="getSubmissionStatusType(mySubmission.status)" 
                size="large"
              >
                {{ getSubmissionStatusText(mySubmission.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="得分" v-if="mySubmission.score !== null">
              <span class="score-display">
                {{ mySubmission.score }} 分
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="评语" v-if="mySubmission.comment">
              <div class="comment-display">{{ mySubmission.comment }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
        <el-empty v-else description="尚未提交作业" :image-size="100" />
      </div>

      <!-- 授权管理 -->
      <div class="grading-auth" v-if="userStore.isTeacher() && isAssignmentOwner">
        <h3>批改授权</h3>
        <el-card>
          <el-table :data="gradingAuths" style="width: 100%">
            <el-table-column prop="teacher.realName" label="被授权教师" />
            <el-table-column prop="teacher.username" label="用户名" />
            <el-table-column prop="createTime" label="授权时间">
              <template #default="scope">
                {{ formatDateTime(scope.row.createTime) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="scope">
                <el-button
                  size="small"
                  :icon="CircleClose"
                  @click="handleRevokeAuth(scope.row.teacher.id)"
                  class="action-btn action-btn-revoke"
                >
                  取消授权
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>

      <!-- 教师视角：提交列表 -->
      <div class="submissions-list" v-if="userStore.isTeacher()">
        <h3>提交列表</h3>
        <el-table :data="submissions" style="width: 100%">
          <el-table-column prop="student.realName" label="学生姓名" />
          <el-table-column label="学号">
            <template #default="scope">
              {{ scope.row.student?.studentId || scope.row.student?.username || '-' }}
            </template>
          </el-table-column>
          <el-table-column prop="submitTime" label="提交时间">
            <template #default="scope">
              {{ formatDateTime(scope.row.submitTime) }}
            </template>
          </el-table-column>
          <el-table-column label="附件" width="100">
            <template #default="scope">
              <el-tag v-if="getSubmissionAttachments(scope.row.attachments).length > 0" type="success" size="small">
                {{ getSubmissionAttachments(scope.row.attachments).length }}个
              </el-tag>
              <span v-else style="color: #909399">无</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态">
            <template #default="scope">
              <el-tag :type="getSubmissionStatusType(scope.row.status)">
                {{ getSubmissionStatusText(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="score" label="得分">
            <template #default="scope">
              <span v-if="scope.row.score !== null" style="color: #409EFF; font-weight: bold">
                {{ scope.row.score }} 分
              </span>
              <span v-else style="color: #909399">未评分</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200">
            <template #default="scope">
              <div class="action-buttons">
                <el-button 
                  v-if="scope.row.status !== 'GRADED'"
                  size="small"
                  :icon="Edit"
                  @click="handleGradeSubmission(scope.row)"
                  class="action-btn action-btn-grade"
                >
                  批改
                </el-button>
                <el-tag 
                  v-if="scope.row.status === 'GRADED'"
                  type="info"
                  size="small"
                >
                  已完成
                </el-tag>
                <el-button 
                  v-if="scope.row.status === 'SUBMITTED'"
                  size="small"
                  :icon="RefreshLeft"
                  @click="handleRejectSubmission(scope.row)"
                  class="action-btn action-btn-reject"
                >
                  退回
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>

    <!-- 授权对话框 -->
    <el-dialog
      v-model="showAuthDialog"
      title="授权批改"
      width="500px"
    >
      <el-form :model="authForm" label-width="100px">
        <el-form-item label="选择教师">
          <el-select
            v-model="authForm.teacherId"
            filterable
            placeholder="请选择要授权的教师"
            style="width: 100%"
          >
            <el-option
              v-for="teacher in availableTeachers"
              :key="teacher.id"
              :label="`${teacher.realName} (${teacher.username})`"
              :value="teacher.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAuthDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAuthorize" :loading="authorizing">
          确定授权
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Edit, CircleClose, RefreshLeft } from '@element-plus/icons-vue'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const assignment = ref(null)
const submissions = ref([])
const mySubmission = ref(null)
const totalStudents = ref(0)
const gradingAuths = ref([])
const showAuthDialog = ref(false)
const authorizing = ref(false)
const availableTeachers = ref([])
const authForm = reactive({
  teacherId: null
})

const canSubmit = computed(() => {
  if (!assignment.value) return false
  const now = new Date()
  const deadline = new Date(assignment.value.deadline)
  // 超过截止时间不能提交
  if (deadline <= now) return false
  // 未提交过，可以提交
  if (!mySubmission.value) return true
  // 如果已提交但被退回，可以重新提交
  return mySubmission.value.status === 'REJECTED'
})

const isAssignmentOwner = computed(() => {
  return assignment.value?.teacher?.id === userStore.user.id
})

const loadAssignment = async () => {
  loading.value = true
  try {
    const response = await api.get(`/assignments/${route.params.id}`)
    if (response.data.code === 200) {
      assignment.value = response.data.data
      // 计算状态
      const now = new Date()
      const deadline = new Date(assignment.value.deadline)
      if (deadline < now) {
        assignment.value.status = 'ENDED'
      } else if (assignment.value.createTime && new Date(assignment.value.createTime) < now) {
        assignment.value.status = 'IN_PROGRESS'
      } else {
        assignment.value.status = 'NOT_STARTED'
      }
      // 作业加载完成后，如果是教师，加载班级学生数
      if (userStore.isTeacher() && assignment.value?.classEntity?.id) {
        await loadClassStudents()
      }
    }
  } catch (error) {
    ElMessage.error('加载作业详情失败')
  } finally {
    loading.value = false
  }
}

const loadSubmissions = async () => {
  try {
    const response = await api.get(`/assignments/${route.params.id}/submissions`)
    if (response.data.code === 200) {
      submissions.value = response.data.data || []
      
      // 学生视角：查找自己的提交
      if (userStore.isStudent()) {
        mySubmission.value = submissions.value.find(
          s => s.student?.id === userStore.user.id
        )
      }
    }
  } catch (error) {
    ElMessage.error('加载提交列表失败')
  }
}

const loadClassStudents = async () => {
  if (!assignment.value?.classEntity?.id) {
    totalStudents.value = 0
    return
  }
  try {
    const response = await api.get(`/classes/${assignment.value.classEntity.id}`)
    if (response.data.code === 200 && response.data.data) {
      const students = response.data.data.students || []
      totalStudents.value = students.length
    } else {
      totalStudents.value = 0
    }
  } catch (error) {
    console.error('加载班级学生失败:', error)
    totalStudents.value = 0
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
    ENDED: '已截止'
  }
  return map[status] || status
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

const handleSubmit = () => {
  router.push(`/assignments/${route.params.id}/submit`)
}

const handleGrade = () => {
  if (submissions.value.length === 0) {
    ElMessage.info('暂无提交记录')
    return
  }
  // 跳转到第一个未批改的提交，如果没有则跳转到第一个
  const ungraded = submissions.value.find(s => s.status !== 'GRADED')
  if (ungraded) {
    router.push(`/assignments/${route.params.id}/grade/${ungraded.id}`)
  } else {
    router.push(`/assignments/${route.params.id}/grade/${submissions.value[0].id}`)
  }
}

const handleViewSubmission = (submission) => {
  // 直接跳转到批改页面查看
  router.push(`/assignments/${route.params.id}/grade/${submission.id}`)
}

const handleGradeSubmission = (submission) => {
  router.push(`/assignments/${route.params.id}/grade/${submission.id}`)
}

const handleRejectSubmission = async (submission) => {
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
    
    try {
      const params = reason ? { reason } : {}
      const response = await api.put(
        `/assignments/submissions/${submission.id}/reject`,
        null,
        { params }
      )
      
      if (response.data.code === 200) {
        ElMessage.success('已退回，学生可以重新提交')
        loadSubmissions()
      } else {
        ElMessage.error(response.data.message || '退回失败')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '退回失败')
    }
  } catch (error) {
    // 用户取消
  }
}

const getSubmissionAttachments = (attachmentsJson) => {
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

const getFileName = (url, index) => {
  if (!url) return `附件${index + 1}`
  if (url.startsWith('file:')) {
    const fileName = url.replace('file:', '').split('/').pop()
    return fileName || `附件${index + 1}`
  }
  if (url.includes('/')) {
    const fileName = url.split('/').pop()
    return fileName || `附件${index + 1}`
  }
  return `附件${index + 1}`
}

// 将相对路径转换为完整URL
const getAttachmentUrl = (url) => {
  if (!url) return '#'
  
  // 如果已经是完整URL（http或https），直接返回
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  
  // 处理 file: 前缀的情况
  if (url.startsWith('file:')) {
    const path = url.replace('file:', '')
    // 仏assignments/xxx.png 转换为 /api/assignments/files/xxx.png
    const filename = path.split('/').pop()
    return `/api/assignments/files/${filename}`
  }
  
  // 其他情况，也当作相对路径处理
  return `/api/assignments/files/${url}`
}

const loadGradingAuths = async () => {
  if (!isAssignmentOwner.value) return
  try {
    const response = await api.get(`/assignments/${route.params.id}/grading-auths`)
    if (response.data.code === 200) {
      gradingAuths.value = response.data.data || []
    }
  } catch (error) {
    // 忽略错误
  }
}

const loadAvailableTeachers = async () => {
  try {
    const response = await api.get('/users?role=TEACHER')
    if (response.data.code === 200) {
      availableTeachers.value = response.data.data || []
      // 过滤掉当前用户和已授权的教师
      const authorizedIds = gradingAuths.value.map(a => a.teacher.id)
      availableTeachers.value = availableTeachers.value.filter(
        t => t.id !== userStore.user.id && !authorizedIds.includes(t.id)
      )
    }
  } catch (error) {
    ElMessage.error('加载教师列表失败')
  }
}

const handleAuthorize = async () => {
  if (!authForm.teacherId) {
    ElMessage.warning('请选择要授权的教师')
    return
  }
  
  authorizing.value = true
  try {
    const response = await api.post(
      `/assignments/${route.params.id}/authorize-grading?teacherId=${authForm.teacherId}`
    )
    if (response.data.code === 200) {
      ElMessage.success('授权成功')
      showAuthDialog.value = false
      authForm.teacherId = null
      loadGradingAuths()
      loadAvailableTeachers()
    } else {
      ElMessage.error(response.data.message || '授权失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '授权失败')
  } finally {
    authorizing.value = false
  }
}

const handleRevokeAuth = async (teacherId) => {
  try {
    await ElMessageBox.confirm('确定要取消授权吗？', '确认取消', {
      type: 'warning'
    })
    
    const response = await api.delete(
      `/assignments/${route.params.id}/authorize-grading/${teacherId}`
    )
    if (response.data.code === 200) {
      ElMessage.success('取消授权成功')
      loadGradingAuths()
      loadAvailableTeachers()
    } else {
      ElMessage.error(response.data.message || '取消授权失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '取消授权失败')
    }
  }
}

onMounted(() => {
  loadAssignment()
  loadSubmissions()
  if (userStore.isTeacher()) {
    loadGradingAuths()
  }
})

// 监听授权对话框
watch(showAuthDialog, (val) => {
  if (val) {
    loadAvailableTeachers()
  }
})
</script>

<style scoped>
.assignment-detail {
  padding: 20px;
  max-width: 1400px;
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

.my-submission,
.submissions-list {
  margin-top: 30px;
  padding: 20px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.my-submission h3,
.submissions-list h3 {
  margin-bottom: 20px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  padding-bottom: 10px;
  border-bottom: 2px solid #e6a23c;
}

.submission-content-display {
  padding: 15px;
  background-color: #f9fafb;
  border-radius: 4px;
  line-height: 1.8;
  min-height: 50px;
}

.score-display {
  font-size: 24px;
  color: #409eff;
  font-weight: bold;
}

.comment-display {
  padding: 10px;
  background-color: #f0f9ff;
  border-left: 3px solid #409eff;
  border-radius: 4px;
  line-height: 1.6;
}

:deep(.el-descriptions__label) {
  font-weight: 600;
  color: #606266;
}

:deep(.el-table) {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

:deep(.el-table th) {
  background-color: #fafafa;
  font-weight: 600;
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

.action-btn-revoke {
  color: #f56c6c;
  border-color: #f56c6c;
  background: #fef0f0;
}

.action-btn-revoke:hover {
  background: #f56c6c;
  color: #ffffff;
  border-color: #f56c6c;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(245, 108, 108, 0.3);
}

.action-btn-grade {
  color: #2d8659;
  border-color: #2d8659;
  background: #f0f9f5;
}

.action-btn-grade:hover {
  background: #2d8659;
  color: #ffffff;
  border-color: #2d8659;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(45, 134, 89, 0.3);
}

.action-btn-reject {
  color: #e6a23c;
  border-color: #e6a23c;
  background: #fdf6ec;
}

.action-btn-reject:hover {
  background: #e6a23c;
  color: #ffffff;
  border-color: #e6a23c;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(230, 162, 60, 0.3);
}
</style>
