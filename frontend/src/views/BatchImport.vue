<template>
  <div class="batch-import">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>批量导入学生</span>
          <el-button @click="$router.back()">返回</el-button>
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
            <p>1. 请先下载Excel模板文件</p>
            <p>2. 按照模板格式填写学生信息：</p>
            <p>&nbsp;&nbsp;- 必填：学号、姓名</p>
            <p>&nbsp;&nbsp;- 可选：用户名（不填默认=姓名）、密码（不填默认=学号）、邮箱、手机号</p>
            <p>3. 上传填写好的Excel文件进行导入（导入后学生可以自行完善邮箱和手机号）</p>
          </div>
        </template>
      </el-alert>

      <!-- 模板下载 -->
      <el-card shadow="never" style="margin-bottom: 20px">
        <template #header>
          <span>步骤1：下载模板</span>
        </template>
        <el-button type="primary" @click="downloadTemplate" :loading="downloading">
          <el-icon><Download /></el-icon>
          下载Excel模板
        </el-button>
      </el-card>

      <!-- 文件上传 -->
      <el-card shadow="never" style="margin-bottom: 20px">
        <template #header>
          <span>步骤2：上传Excel文件</span>
        </template>
        <el-upload
          ref="uploadRef"
          :auto-upload="false"
          :on-change="handleFileChange"
          :file-list="fileList"
          accept=".xlsx,.xls"
          :limit="1"
        >
          <template #trigger>
            <el-button type="primary">
              <el-icon><Upload /></el-icon>
              选择文件
            </el-button>
          </template>
          <el-button
            style="margin-left: 10px"
            type="success"
            @click="handleImport"
            :loading="importing"
            :disabled="!selectedFile"
          >
            <el-icon><UploadFilled /></el-icon>
            开始导入
          </el-button>
          <template #tip>
            <div class="el-upload__tip">
              只能上传 .xlsx 或 .xls 格式的Excel文件
            </div>
          </template>
        </el-upload>
      </el-card>

      <!-- 导入结果 -->
      <el-card shadow="never" v-if="importResult">
        <template #header>
          <span>导入结果</span>
        </template>
        
        <el-descriptions :column="3" border>
          <el-descriptions-item label="总记录数">
            <el-tag>{{ importResult.total }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="成功数量">
            <el-tag type="success">{{ importResult.success }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="失败数量">
            <el-tag type="danger">{{ importResult.failure }}</el-tag>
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
          <el-table :data="importResult.errors" border max-height="400">
            <el-table-column prop="row" label="行号" width="80" />
            <el-table-column prop="studentId" label="学号" width="120" />
            <el-table-column prop="message" label="错误信息" />
          </el-table>
        </div>

        <!-- 成功提示 -->
        <el-alert
          v-if="importResult.success > 0 && importResult.failure === 0"
          title="导入成功！所有学生已成功导入"
          type="success"
          :closable="false"
          style="margin-top: 20px"
        />
      </el-card>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Download, Upload, UploadFilled } from '@element-plus/icons-vue'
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
    const response = await api.get('/users/import-template', {
      responseType: 'blob'
    })
    
    // 创建下载链接
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'student_import_template.xlsx')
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
    const response = await api.post('/users/batch-import', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    
    if (response.data.code === 200) {
      importResult.value = response.data.data
      ElMessage.success('导入完成')
      
      // 如果全部成功，3秒后返回用户列表
      if (importResult.value.failure === 0) {
        setTimeout(() => {
          router.push('/users')
        }, 3000)
      }
    } else {
      ElMessage.error(response.data.message || '导入失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '导入失败')
  } finally {
    importing.value = false
  }
}
</script>

<style scoped>
.batch-import {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

