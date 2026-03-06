<template>
  <div class="create-class">
    <el-card>
      <template #header>
        <span>创建班级</span>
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

        <el-form-item>
          <el-button type="primary" @click="submit" :loading="saving">创建</el-button>
          <el-button @click="back">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/api'

const router = useRouter()
const formRef = ref()
const saving = ref(false)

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

const submit = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) {
      return
    }
    
    saving.value = true
    try {
      const payload = {
        name: form.name,
        grade: form.grade,
        major: form.major
      }
      const res = await api.post('/classes', payload)
      if (res.data.code === 200) {
        ElMessage.success('创建成功')
        router.push('/classes')
      } else {
        ElMessage.error(res.data.message || '创建失败')
      }
    } catch (e) {
      ElMessage.error(e.response?.data?.message || '创建失败')
    } finally {
      saving.value = false
    }
  })
}

const back = () => {
  router.push('/classes')
}
</script>

<style scoped>
.create-class {
  padding: 20px;
}
</style>
