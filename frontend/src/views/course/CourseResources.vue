<template>
  <div class="course-resources">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>课程资源管理：{{ courseName }}</span>
          <div>
            <el-button 
              v-if="userStore.isTeacher()" 
              type="primary" 
              @click="showUploadDialog = true"
            >
              <el-icon><Upload /></el-icon>
              上传资源
            </el-button>
            <el-button @click="handleBack">返回</el-button>
          </div>
        </div>
      </template>
      
      <!-- 筛选区域 -->
      <div class="filter-section">
        <el-select 
          v-model="filterType" 
          placeholder="资源类型" 
          clearable 
          @change="loadResources"
          style="width: 200px"
        >
          <el-option label="全部" value="" />
          <el-option label="文档" value="DOCUMENT" />
          <el-option label="视频" value="VIDEO" />
          <el-option label="音频" value="AUDIO" />
          <el-option label="图片" value="IMAGE" />
          <el-option label="代码" value="CODE" />
          <el-option label="其他" value="OTHER" />
        </el-select>
        
        <div class="stats">
          共 {{ resources.length }} 个资源
        </div>
      </div>
      
      <!-- 资源列表 -->
      <el-table 
        :data="resources" 
        v-loading="loading"
        style="width: 100%"
      >
        <el-table-column type="index" label="序号" width="60" />
        
        <el-table-column label="文件名" min-width="250">
          <template #default="scope">
            <div class="file-info">
              <el-icon :size="20" :color="getIconColor(scope.row.resourceType)">
                <component :is="getIcon(scope.row.resourceType)" />
              </el-icon>
              <span class="file-name">{{ scope.row.fileName }}</span>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="类型" width="100">
          <template #default="scope">
            <el-tag :type="getTypeColor(scope.row.resourceType)" size="small">
              {{ getTypeName(scope.row.resourceType) }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="大小" width="100">
          <template #default="scope">
            {{ formatFileSize(scope.row.fileSize) }}
          </template>
        </el-table-column>
        
        <el-table-column label="描述" min-width="200">
          <template #default="scope">
            <span class="description">{{ scope.row.description || '-' }}</span>
          </template>
        </el-table-column>
        
        <el-table-column label="上传者" width="120">
          <template #default="scope">
            {{ scope.row.uploader?.realName || scope.row.uploader?.username }}
          </template>
        </el-table-column>
        
        <el-table-column label="上传时间" width="160">
          <template #default="scope">
            {{ formatDateTime(scope.row.uploadTime) }}
          </template>
        </el-table-column>
        
        <el-table-column label="下载次数" width="100">
          <template #default="scope">
            {{ scope.row.downloadCount }}
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="scope">
            <div class="action-buttons">
              <el-button 
                size="small"
                :icon="Download"
                @click="handleDownload(scope.row)"
                class="action-btn action-btn-download"
              >
                下载
              </el-button>
              <el-button 
                v-if="userStore.isTeacher() && scope.row.uploader?.id === userStore.user.id"
                size="small"
                :icon="Edit"
                @click="handleEdit(scope.row)"
                class="action-btn action-btn-edit"
              >
                编辑
              </el-button>
              <el-button 
                v-if="userStore.isTeacher() && scope.row.uploader?.id === userStore.user.id"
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
      <el-empty v-if="!loading && resources.length === 0" description="暂无资源" />
    </el-card>
    
    <!-- 上传对话框 -->
    <el-dialog
      v-model="showUploadDialog"
      title="上传课程资源"
      width="600px"
    >
      <el-form :model="uploadForm" label-width="100px">
        <el-form-item label="选择文件" required>
          <el-upload
            ref="uploadRef"
            :auto-upload="false"
            :limit="1"
            :on-change="handleFileChange"
            :on-exceed="handleExceed"
            drag
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">
              将文件拖到此处，或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持文档、视频、音频、图片、代码等各类文件，单个文件不超过100MB
              </div>
            </template>
          </el-upload>
        </el-form-item>
        
        <el-form-item label="文件类型">
          <el-select v-model="uploadForm.resourceType" placeholder="自动识别" clearable>
            <el-option label="文档" value="DOCUMENT" />
            <el-option label="视频" value="VIDEO" />
            <el-option label="音频" value="AUDIO" />
            <el-option label="图片" value="IMAGE" />
            <el-option label="代码" value="CODE" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="资源描述">
          <el-input
            v-model="uploadForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入资源描述（可选）"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="showUploadDialog = false">取消</el-button>
        <el-button type="primary" @click="handleUpload" :loading="uploading">
          上传
        </el-button>
      </template>
    </el-dialog>
    
    <!-- 编辑对话框 -->
    <el-dialog
      v-model="showEditDialog"
      title="编辑资源描述"
      width="500px"
    >
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="文件名">
          <el-input :value="editForm.fileName" disabled />
        </el-form-item>
        <el-form-item label="资源描述">
          <el-input
            v-model="editForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入资源描述"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" @click="handleUpdate" :loading="updating">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  Upload, Download, UploadFilled, 
  Document, VideoPlay, Headset, Picture, 
  Files, Folder, Edit, Delete
} from '@element-plus/icons-vue'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const uploading = ref(false)
const updating = ref(false)
const resources = ref([])
const courseName = ref('')
const filterType = ref('')
const showUploadDialog = ref(false)
const showEditDialog = ref(false)
const uploadRef = ref()

const uploadForm = reactive({
  file: null,
  resourceType: '',
  description: ''
})

const editForm = reactive({
  id: null,
  fileName: '',
  description: ''
})

const loadCourse = async () => {
  try {
    const response = await api.get(`/courses/${route.params.id}`)
    if (response.data.code === 200) {
      courseName.value = response.data.data.name
    }
  } catch (error) {
    console.error('加载课程信息失败:', error)
  }
}

const loadResources = async () => {
  loading.value = true
  try {
    const params = { courseId: route.params.id }
    if (filterType.value) {
      params.resourceType = filterType.value
    }
    
    const response = await api.get('/course-resources', { params })
    if (response.data.code === 200) {
      resources.value = response.data.data || []
    }
  } catch (error) {
    ElMessage.error('加载资源列表失败')
  } finally {
    loading.value = false
  }
}

const handleFileChange = (file) => {
  uploadForm.file = file.raw
}

const handleExceed = () => {
  ElMessage.warning('每次只能上传一个文件')
}

const handleUpload = async () => {
  if (!uploadForm.file) {
    ElMessage.warning('请选择要上传的文件')
    return
  }
  
  uploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', uploadForm.file)
    formData.append('courseId', route.params.id)
    if (uploadForm.description) {
      formData.append('description', uploadForm.description)
    }
    if (uploadForm.resourceType) {
      formData.append('resourceType', uploadForm.resourceType)
    }
    
    const response = await api.post('/course-resources/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    
    if (response.data.code === 200) {
      ElMessage.success('上传成功')
      showUploadDialog.value = false
      uploadForm.file = null
      uploadForm.description = ''
      uploadForm.resourceType = ''
      uploadRef.value?.clearFiles()
      loadResources()
    } else {
      ElMessage.error(response.data.message || '上传失败')
    }
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error(error.response?.data?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

const handleDownload = async (resource) => {
  try {
    // 显示加载状态
    const loadingMsg = ElMessage({
      message: '正在下载文件...',
      type: 'info',
      duration: 0
    })
    
    // 使用fetch通过Vite代理下载
    const response = await fetch(`/api/course-resources/download/${resource.id}`, {
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('token')}`
      }
    })
    
    // 关闭加载提示
    loadingMsg.close()
    
    if (!response.ok) {
      // 尝试获取错误信息
      const errorText = await response.text()
      console.error('下载失败:', response.status, errorText)
      throw new Error(`下载失败: ${response.status} ${response.statusText}`)
    }
    
    // 获取文件blob
    const blob = await response.blob()
    
    // 创建下载链接
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.style.display = 'none'
    a.href = url
    a.download = resource.fileName
    
    // 触发下载
    document.body.appendChild(a)
    a.click()
    
    // 清理
    setTimeout(() => {
      window.URL.revokeObjectURL(url)
      document.body.removeChild(a)
    }, 100)
    
    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载失败:', error)
    ElMessage.error(`下载失败：${error.message || '请重试'}`)
  }
}

const handleEdit = (resource) => {
  editForm.id = resource.id
  editForm.fileName = resource.fileName
  editForm.description = resource.description || ''
  showEditDialog.value = true
}

const handleUpdate = async () => {
  updating.value = true
  try {
    const response = await api.put(`/course-resources/${editForm.id}`, {
      description: editForm.description
    })
    
    if (response.data.code === 200) {
      ElMessage.success('更新成功')
      showEditDialog.value = false
      loadResources()
    } else {
      ElMessage.error(response.data.message || '更新失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '更新失败')
  } finally {
    updating.value = false
  }
}

const handleDelete = async (resource) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除资源"${resource.fileName}"吗？`,
      '确认删除',
      { type: 'warning' }
    )
    
    const response = await api.delete(`/course-resources/${resource.id}`)
    if (response.data.code === 200) {
      ElMessage.success('删除成功')
      loadResources()
    } else {
      ElMessage.error(response.data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleBack = () => {
  router.back()
}

const getIcon = (type) => {
  const iconMap = {
    'DOCUMENT': Document,
    'VIDEO': VideoPlay,
    'AUDIO': Headset,
    'IMAGE': Picture,
    'CODE': Files,
    'OTHER': Folder
  }
  return iconMap[type] || Folder
}

const getIconColor = (type) => {
  const colorMap = {
    'DOCUMENT': '#409eff',
    'VIDEO': '#f56c6c',
    'AUDIO': '#e6a23c',
    'IMAGE': '#67c23a',
    'CODE': '#909399',
    'OTHER': '#909399'
  }
  return colorMap[type] || '#909399'
}

const getTypeName = (type) => {
  const nameMap = {
    'DOCUMENT': '文档',
    'VIDEO': '视频',
    'AUDIO': '音频',
    'IMAGE': '图片',
    'CODE': '代码',
    'OTHER': '其他'
  }
  return nameMap[type] || '其他'
}

const getTypeColor = (type) => {
  const colorMap = {
    'DOCUMENT': '',
    'VIDEO': 'danger',
    'AUDIO': 'warning',
    'IMAGE': 'success',
    'CODE': 'info',
    'OTHER': 'info'
  }
  return colorMap[type] || 'info'
}

const formatFileSize = (bytes) => {
  if (!bytes) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(2) + ' KB'
  if (bytes < 1024 * 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(2) + ' MB'
  return (bytes / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  return new Date(dateTime).toLocaleString('zh-CN')
}

onMounted(() => {
  loadCourse()
  loadResources()
})
</script>

<style scoped>
.course-resources {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.filter-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.stats {
  color: #606266;
  font-size: 14px;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.description {
  color: #606266;
  font-size: 13px;
}

:deep(.el-upload-dragger) {
  padding: 40px;
}

:deep(.el-icon--upload) {
  font-size: 67px;
  color: #409eff;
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

.action-btn-download {
  color: #409eff;
  border-color: #409eff;
  background: #ecf5ff;
}

.action-btn-download:hover {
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
