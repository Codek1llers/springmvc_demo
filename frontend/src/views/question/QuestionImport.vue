<template>
  <div class="question-import">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="header-title">批量导入题目</span>
          <el-button @click="$router.back()" icon="Back">返回</el-button>
        </div>
      </template>
      
      <!-- 操作说明 -->
      <el-alert
        title="导入说明"
        type="info"
        :closable="false"
        style="margin-bottom: 20px"
      >
        <template #default>
          <div style="line-height: 1.8">
            <p><strong>1. 请先下载Excel模板文件</strong></p>
            <p><strong>2. 按照模板格式填写题目信息：</strong></p>
            <p style="margin-left: 20px">• 必填字段：课程ID、题型、题干、答案</p>
            <p style="margin-left: 20px">• 题型可选值：SINGLE_CHOICE（单选）/ MULTIPLE_CHOICE（多选）/ TRUE_FALSE（判断）/ FILL_BLANK（填空）/ SHORT_ANSWER（简答）</p>
            <p style="margin-left: 20px">• 选择题必须填写选项A和B，选项C、D可选</p>
            <p style="margin-left: 20px">• 答案格式：单选题（A）、多选题（A,B）、判断题（A或B）、填空/简答（文本）</p>
            <p style="margin-left: 20px">• 难度可选值：EASY（简单）/ MEDIUM（中等）/ HARD（困难），默认为MEDIUM</p>
            <p><strong>3. 上传填写好的Excel文件进行导入</strong></p>
          </div>
        </template>
      </el-alert>

      <!-- 模板下载 -->
      <el-card shadow="never" style="margin-bottom: 20px">
        <template #header>
          <span><el-icon><DocumentAdd /></el-icon> 步骤1：下载模板</span>
        </template>
        <el-button type="primary" icon="Download" @click="downloadTemplate" :loading="downloading">
          下载Excel模板
        </el-button>
        <span style="margin-left: 15px; color: #909399; font-size: 13px">
          模板中包含示例数据，请参考填写
        </span>
      </el-card>

      <!-- 文件上传 -->
      <el-card shadow="never" style="margin-bottom: 20px">
        <template #header>
          <span><el-icon><Upload /></el-icon> 步骤2：上传Excel文件</span>
        </template>
        <el-upload
          ref="uploadRef"
          :auto-upload="false"
          :on-change="handleFileChange"
          :file-list="fileList"
          accept=".xlsx,.xls"
          :limit="1"
          drag
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">
            将文件拖到此处，或<em>点击选择</em>
          </div>
          <template #tip>
            <div class="el-upload__tip">
              只能上传 .xlsx 或 .xls 格式的Excel文件，文件大小不超过5MB
            </div>
          </template>
        </el-upload>
        
        <el-button
          style="margin-top: 20px"
          type="success"
          icon="UploadFilled"
          @click="handleImport"
          :loading="importing"
          :disabled="!selectedFile"
          size="large"
        >
          开始导入
        </el-button>
      </el-card>

      <!-- 导入结果 -->
      <el-card shadow="never" v-if="importResult">
        <template #header>
          <span><el-icon><DataAnalysis /></el-icon> 导入结果</span>
        </template>
        
        <el-descriptions :column="3" border size="large">
          <el-descriptions-item label="总记录数" label-align="center" align="center">
            <el-tag size="large">{{ importResult.total }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="成功数量" label-align="center" align="center">
            <el-tag type="success" size="large">{{ importResult.success }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="失败数量" label-align="center" align="center">
            <el-tag type="danger" size="large">{{ importResult.failure }}</el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 错误列表 -->
        <div v-if="importResult.errors && importResult.errors.length > 0" style="margin-top: 20px">
          <el-alert
            title="导入错误详情"
            type="error"
            :closable="false"
            style="margin-bottom: 10px"
          />
          <el-table :data="importResult.errors" border max-height="400" stripe>
            <el-table-column prop="row" label="行号" width="80" align="center" />
            <el-table-column prop="studentId" label="题目内容" min-width="200" show-overflow-tooltip />
            <el-table-column prop="message" label="错误信息" min-width="200" />
          </el-table>
        </div>

        <!-- 成功提示 -->
        <el-result
          v-if="importResult.success > 0 && importResult.failure === 0"
          icon="success"
          title="导入成功！"
          :sub-title="`成功导入 ${importResult.success} 道题目`"
        >
          <template #extra>
            <el-button type="primary" @click="$router.push('/questions')">
              查看题库
            </el-button>
          </template>
        </el-result>

        <!-- 部分成功提示 -->
        <el-result
          v-else-if="importResult.success > 0 && importResult.failure > 0"
          icon="warning"
          title="部分导入成功"
          :sub-title="`成功导入 ${importResult.success} 道题目，${importResult.failure} 道题目导入失败`"
        >
          <template #extra>
            <el-button type="primary" @click="$router.push('/questions')">
              查看题库
            </el-button>
            <el-button @click="resetImport">重新导入</el-button>
          </template>
        </el-result>

        <!-- 全部失败提示 -->
        <el-result
          v-else
          icon="error"
          title="导入失败"
          sub-title="请检查Excel文件格式是否正确"
        >
          <template #extra>
            <el-button type="primary" @click="resetImport">重新导入</el-button>
          </template>
        </el-result>
      </el-card>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { 
  Download, Upload, UploadFilled, DocumentAdd, 
  DataAnalysis, Back 
} from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const uploadRef = ref()
const fileList = ref([])
const selectedFile = ref(null)
const downloading = ref(false)
const importing = ref(false)
const importResult = ref(null)

// 下载模板
const downloadTemplate = async () => {
  downloading.value = true
  try {
    const response = await api.get('/questions/import-template', {
      responseType: 'blob'
    })
    
    // 创建下载链接
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'question_import_template.xlsx')
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    
    ElMessage.success('模板下载成功')
  } catch (error) {
    ElMessage.error('模板下载失败')
  } finally {
    downloading.value = false
  }
}

// 文件选择变化
const handleFileChange = (file) => {
  selectedFile.value = file.raw
  importResult.value = null
}

// 执行导入
const handleImport = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择文件')
    return
  }
  
  importing.value = true
  const formData = new FormData()
  formData.append('file', selectedFile.value)
  
  try {
    const response = await api.post('/questions/batch-import', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    
    if (response.data.code === 200) {
      importResult.value = response.data.data
      ElMessage.success('导入完成')
    } else {
      ElMessage.error(response.data.message || '导入失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '导入失败')
  } finally {
    importing.value = false
  }
}

// 重置导入
const resetImport = () => {
  fileList.value = []
  selectedFile.value = null
  importResult.value = null
  if (uploadRef.value) {
    uploadRef.value.clearFiles()
  }
}
</script>

<style scoped>
.question-import {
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

:deep(.el-upload-dragger) {
  padding: 40px;
}

:deep(.el-icon--upload) {
  font-size: 67px;
  color: #409eff;
  margin-bottom: 16px;
}

:deep(.el-upload__text) {
  font-size: 14px;
  color: #606266;
}

:deep(.el-upload__text em) {
  color: #409eff;
  font-style: normal;
}

:deep(.el-card__header) {
  background: #f5f7fa;
  font-weight: 600;
}
</style>
