<template>
  <div class="profile">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>个人信息</span>
        </div>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px" style="max-width: 600px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="角色">
          <el-tag :type="getRoleType(form.role)">
            {{ getRoleText(form.role) }}
          </el-tag>
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="工号" v-if="form.role === 'TEACHER'">
          <el-input v-model="form.teacherId" disabled />
        </el-form-item>
        <el-form-item label="学号" v-if="form.role === 'STUDENT'">
          <el-input v-model="form.studentId" disabled />
        </el-form-item>
        <el-form-item label="注册时间">
          <el-input :value="formatDate(form.createTime)" disabled />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleUpdate" :loading="saving">保存</el-button>
          <el-button @click="handleChangePassword">修改密码</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  username: '',
  role: '',
  realName: '',
  email: '',
  phone: '',
  teacherId: '',
  studentId: '',
  createTime: null
})

// 表单验证规则
const validateEmail = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入邮箱'))
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) {
    callback(new Error('请输入正确的邮箱格式'))
  } else {
    callback()
  }
}

const validatePhone = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入手机号'))
  } else if (!/^1[3-9]\d{9}$/.test(value)) {
    callback(new Error('请输入正确的手机号格式'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度在2到20个字符', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度在2到20个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { validator: validateEmail, trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { validator: validatePhone, trigger: 'blur' }
  ]
}

const payload = {
  realName: form.realName,
  email: form.email,
  phone: form.phone
}
const originalForm = ref({})

const loadProfile = async () => {
  if (!userStore.user?.id) {
    ElMessage.warning('用户信息不存在')
    return
  }
  
  loading.value = true
  try {
    const response = await api.get(`/users/${userStore.user.id}`)
    if (response.data.code === 200 && response.data.data) {
      const user = response.data.data
      form.username = user.username || ''
      form.role = user.role || ''
      form.realName = user.realName || ''
      form.email = user.email || ''
      form.phone = user.phone || ''
      form.teacherId = user.teacherId || ''
      form.studentId = user.studentId || ''
      form.createTime = user.createTime || null
      
      // 保存原始数据用于重置（深拷贝）
      originalForm.value = JSON.parse(JSON.stringify(form))
    } else {
      ElMessage.error('加载用户信息失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载用户信息失败')
  } finally {
    loading.value = false
  }
}

const handleUpdate = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) {
      return
    }
    
    // 检查用户名是否与原来相同
    if (
        form.username && originalForm.value.username && form.username !== originalForm.value.username
    ) {
      payload.username = form.username
    }


    if (!userStore.user?.id) {
      ElMessage.warning('用户信息不存在')
      return
    }
    
    saving.value = true
    try {
      const response = await api.put(`/users/${userStore.user.id}`, {
        username: form.username,
        realName: form.realName,
        email: form.email,
        phone: form.phone
      })
      if (response.data.code === 200) {
        ElMessage.success('更新成功')
        // 更新本地用户信息
        if (userStore.user) {
          userStore.user.username = form.username
          userStore.user.realName = form.realName
          userStore.user.email = form.email
          userStore.user.phone = form.phone
          localStorage.setItem('user', JSON.stringify(userStore.user))
        }
        // 更新原始数据
        originalForm.value = { ...form }
      } else {
        ElMessage.error(response.data.message || '更新失败')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '更新失败')
    } finally {
      saving.value = false
    }
  })
}

const getRoleType = (role) => {
  const map = {
    ADMIN: 'danger',
    TEACHER: 'warning',
    STUDENT: 'success'
  }
  return map[role] || 'info'
}

const getRoleText = (role) => {
  const map = {
    ADMIN: '管理员',
    TEACHER: '教师',
    STUDENT: '学生'
  }
  return map[role] || role
}

const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const handleChangePassword = () => {
  router.push('/change-password')
}

onMounted(() => {
  loadProfile()
})
</script>

<style scoped>
.profile {
  padding: 20px;
}
</style>

