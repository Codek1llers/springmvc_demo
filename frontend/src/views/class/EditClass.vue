<template>
  <div class="edit-class" v-loading="loading">
    <el-card>
      <template #header>
        <span>编辑班级</span>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" style="max-width: 600px">
        <el-form-item label="班级名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入班级名称" />
        </el-form-item>

        <el-form-item label="年级" prop="grade">
          <el-input v-model="form.grade" placeholder="例如:2024级" />
        </el-form-item>

        <el-form-item label="专业" prop="major">
          <el-input v-model="form.major" placeholder="请输入专业名称" />
        </el-form-item>

        <el-form-item label="班主任">
          <el-input :value="teacherName" disabled placeholder="班主任创建后不可更改" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submit" :loading="saving">保存</el-button>
          <el-button @click="handleBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/api'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)
const saving = ref(false)
const teacherName = ref('')

const form = reactive({
  name: '',
  grade: '',
  major: ''
})

const rules = {
  name: [
    { required: true, message: '请输入班级名称', trigger: 'blur' },
    { min: 2, max: 50, message: '班级名称长度在2到50个字符', trigger: 'blur' }
  ],
  grade: [
    { required: true, message: '请输入年级', trigger: 'blur' }
  ],
  major: [
    { required: true, message: '请输入专业', trigger: 'blur' }
  ]
}

// 加载班级详情
const loadClassDetail = async () => {
  loading.value = true
  try {
    const classId = route.params.id
    const response = await api.get(`/classes/${classId}`)
    if (response.data.code === 200 && response.data.data) {
      const classData = response.data.data
      form.name = classData.name || ''
      form.grade = classData.grade || ''
      form.major = classData.major || ''
      teacherName.value = classData.teacher?.realName || classData.teacher?.username || '未设置'
    } else {
      ElMessage.error('加载班级详情失败')
      router.push('/classes')
    }
  } catch (error) {
    ElMessage.error('加载班级详情失败')
    router.push('/classes')
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) {
      return
    }
    
    saving.value = true
    try {
      const classId = route.params.id
      const payload = {
        name: form.name,
        grade: form.grade,
        major: form.major
      }
      const res = await api.put(`/classes/${classId}`, payload)
      if (res.data.code === 200) {
        ElMessage.success('更新成功')
        router.push(`/classes/${classId}`)
      } else {
        ElMessage.error(res.data.message || '更新失败')
      }
    } catch (e) {
      ElMessage.error(e.response?.data?.message || '更新失败')
    } finally {
      saving.value = false
    }
  })
}

const handleBack = () => {
  router.push(`/classes/${route.params.id}`)
}

onMounted(() => {
  loadClassDetail()
})
</script>

<style scoped>
.edit-class {
  padding: 20px;
}
</style>

