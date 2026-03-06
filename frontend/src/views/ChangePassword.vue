<template>
  <div class="change-password">
    <el-card>
      <template #header>
        <span>修改密码</span>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px" style="max-width: 500px">
        <el-form-item label="旧密码" prop="oldPassword">
          <el-input 
            v-model="form.oldPassword" 
            type="password" 
            placeholder="请输入旧密码" 
            show-password 
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input 
            v-model="form.newPassword" 
            type="password" 
            placeholder="请输入新密码（至少8位，包含字母和数字）" 
            show-password
            @input="onNewPasswordChange"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input 
            v-model="form.confirmPassword" 
            type="password" 
            placeholder="请再次输入新密码" 
            show-password
            @input="validateConfirmPasswordField"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="loading">保存</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import api from '@/api'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 密码强度验证
const validatePassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入新密码'))
  } else if (value.length < 8) {
    callback(new Error('密码长度至少8位'))
  } else if (!/(?=.*[a-zA-Z])(?=.*\d)/.test(value)) {
    callback(new Error('密码必须包含字母和数字'))
  } else {
    callback()
  }
}

// 确认密码验证
const validateConfirmPassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请确认新密码'))
  } else if (value !== form.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

// 当新密码改变时，重新验证确认密码
const onNewPasswordChange = () => {
  if (form.confirmPassword) {
    // 延迟一下，确保form.newPassword已经更新
    setTimeout(() => {
      formRef.value?.validateField('confirmPassword')
    }, 100)
  }
}

// 当确认密码输入时，实时验证
const validateConfirmPasswordField = () => {
  if (form.confirmPassword && form.newPassword) {
    formRef.value?.validateField('confirmPassword')
  }
}

const rules = {
  oldPassword: [
    { required: true, message: '请输入旧密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { validator: validatePassword, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: ['blur', 'change'] }
  ]
}

const handleSubmit = async () => {
  // 先手动检查两次密码是否一致
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.error('两次输入的密码不一致，请重新输入')
    formRef.value?.validateField('confirmPassword')
    return
  }
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      // 再次确认两次密码一致（双重保险）
      if (form.newPassword !== form.confirmPassword) {
        ElMessage.error('两次输入的密码不一致')
        return
      }
      
      if (!userStore.user?.id) {
        ElMessage.warning('用户信息不存在')
        return
      }
      
      loading.value = true
      try {
        const response = await api.put(`/users/${userStore.user.id}/password`, {
          oldPassword: form.oldPassword,
          newPassword: form.newPassword
        })
        if (response.data.code === 200) {
          ElMessage.success('密码修改成功，请重新登录')
          // 延迟跳转
          setTimeout(() => {
            userStore.logout()
            router.push('/login')
          }, 1500)
        } else {
          ElMessage.error(response.data.message || '密码修改失败')
        }
      } catch (error) {
        ElMessage.error(error.response?.data?.message || '密码修改失败')
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.change-password {
  padding: 20px;
}
</style>

