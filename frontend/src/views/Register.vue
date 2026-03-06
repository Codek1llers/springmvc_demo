<template>
  <div class="register-container">
    <!-- Background with gradient -->
    <div class="background-gradient"></div>
    
    <!-- Glassmorphism register card -->
    <div class="glass-card">
      <!-- Logo section -->
      <div class="logo-section">
        <img src="@/assets/logo.png" alt="北京林业大学" class="university-logo" />
        <h1 class="system-title">教师注册</h1>
        <p class="motto">知山知水 · 树木树人</p>
      </div>

      <!-- Register form -->
      <el-form 
        :model="form" 
        :rules="rules" 
        ref="formRef" 
        @submit.prevent="handleRegister"
        class="register-form"
      >
        <el-form-item prop="username">
          <el-input 
            v-model="form.username" 
            placeholder="用户名"
            size="large"
            :prefix-icon="User"
          />
        </el-form-item>
        
        <el-form-item prop="password">
          <el-input 
            v-model="form.password" 
            type="password" 
            placeholder="密码 (至少8位，包含字母和数字)"
            size="large"
            :prefix-icon="Lock"
            show-password 
          />
        </el-form-item>

        <el-form-item prop="confirmPassword">
          <el-input 
            v-model="form.confirmPassword" 
            type="password" 
            placeholder="确认密码"
            size="large"
            :prefix-icon="Lock"
            show-password 
          />
        </el-form-item>

        <el-form-item prop="realName">
          <el-input 
            v-model="form.realName" 
            placeholder="真实姓名"
            size="large"
            :prefix-icon="UserFilled"
          />
        </el-form-item>

        <el-form-item prop="teacherId">
          <el-input 
            v-model="form.teacherId" 
            placeholder="工号"
            size="large"
            :prefix-icon="Postcard"
          />
        </el-form-item>

        <el-form-item prop="email">
          <el-input 
            v-model="form.email" 
            placeholder="邮箱"
            size="large"
            :prefix-icon="Message"
          />
        </el-form-item>

        <el-form-item prop="phone">
          <el-input 
            v-model="form.phone" 
            placeholder="手机号"
            size="large"
            :prefix-icon="Iphone"
          />
        </el-form-item>

        <el-button 
          type="primary" 
          @click="handleRegister" 
          :loading="loading" 
          size="large"
          class="register-button"
        >
          <span v-if="!loading">注册</span>
          <span v-else>注册中...</span>
        </el-button>

        <div class="footer-links">
          <el-link type="primary" @click="$router.push('/login')" class="login-link">
            ← 返回登录
          </el-link>
        </div>
      </el-form>
    </div>

    <!-- Decorative elements -->
    <div class="decoration decoration-1"></div>
    <div class="decoration decoration-2"></div>
    <div class="decoration decoration-3"></div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, UserFilled, Postcard, Message, Iphone } from '@element-plus/icons-vue'
import api from '@/api'

const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  teacherId: '',
  email: '',
  phone: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

// 密码强度验证
const validatePassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入密码'))
  } else if (value.length < 8) {
    callback(new Error('密码长度至少8位'))
  } else if (!/(?=.*[a-zA-Z])(?=.*\d)/.test(value)) {
    callback(new Error('密码必须包含字母和数字'))
  } else {
    callback()
  }
}

// 手机号验证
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
    { min: 3, max: 20, message: '用户名长度在3到20个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { validator: validatePassword, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度在2到20个字符', trigger: 'blur' }
  ],
  teacherId: [
    { required: true, message: '请输入工号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]+$/, message: '工号只能包含字母和数字', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { validator: validatePhone, trigger: 'blur' }
  ]
}

const handleRegister = async () => {
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const response = await api.post('/auth/teacher/register', {
          username: form.username,
          password: form.password,
          realName: form.realName,
          teacherId: form.teacherId,
          email: form.email,
          phone: form.phone
        })
        if (response.data.code === 200) {
          ElMessage.success('注册成功，请登录')
          // 延迟跳转，让用户看到成功提示
          setTimeout(() => {
            router.push('/login')
          }, 1500)
        } else {
          ElMessage.error(response.data.message || '注册失败')
        }
      } catch (error) {
        const errorMsg = error.response?.data?.message || error.message || '注册失败，请检查网络连接'
        ElMessage.error(errorMsg)
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
/* 
  校徽尺寸自定义变量
  修改下面的 --logo-size 值即可调整校徽大小
*/
:root {
  --logo-size: 120px;
}

.register-container {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: linear-gradient(135deg, #1a5f3f 0%, #2d8659 50%, #1a5f3f 100%);
}

/* Animated background gradient */
.background-gradient {
  position: absolute;
  inset: 0;
  background: 
    radial-gradient(circle at 20% 50%, rgba(45, 134, 89, 0.3) 0%, transparent 50%),
    radial-gradient(circle at 80% 50%, rgba(26, 95, 63, 0.3) 0%, transparent 50%);
  animation: gradientShift 15s ease infinite;
}

@keyframes gradientShift {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

/* Glassmorphism card */
.glass-card {
  position: relative;
  width: 520px;
  max-height: 90vh;
  padding: 48px 40px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(24px) saturate(180%);
  -webkit-backdrop-filter: blur(24px) saturate(180%);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: 
    0 8px 32px rgba(0, 0, 0, 0.12),
    0 2px 8px rgba(0, 0, 0, 0.08),
    inset 0 1px 0 rgba(255, 255, 255, 0.15);
  z-index: 10;
  animation: fadeInUp 0.6s cubic-bezier(0.16, 1, 0.3, 1);
  overflow-y: auto;
}

/* Custom scrollbar for card */
.glass-card::-webkit-scrollbar {
  width: 6px;
}

.glass-card::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.3);
  border-radius: 3px;
}

.glass-card::-webkit-scrollbar-thumb:hover {
  background: rgba(255, 255, 255, 0.4);
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(24px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Logo section */
.logo-section {
  text-align: center;
  margin-bottom: 32px;
}

.university-logo {
  width: var(--logo-size, 120px);
  height: var(--logo-size, 120px);
  margin-bottom: 16px;
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.15));
  animation: logoFloat 3s ease-in-out infinite;
}

@keyframes logoFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

.system-title {
  font-size: 28px;
  font-weight: 600;
  color: #1a5f3f;
  margin: 0 0 8px 0;
  letter-spacing: 0.02em;
}

.motto {
  font-size: 13px;
  color: rgba(26, 95, 63, 0.75);
  margin: 0;
  letter-spacing: 0.1em;
  font-weight: 400;
}

/* Form styling */
.register-form {
  width: 100%;
}

.register-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.register-form :deep(.el-input__wrapper) {
  background: #ffffff;
  border: 1px solid rgba(26, 95, 63, 0.2);
  box-shadow: 0 2px 8px rgba(26, 95, 63, 0.08);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.register-form :deep(.el-input__wrapper:hover) {
  border-color: rgba(26, 95, 63, 0.4);
  box-shadow: 0 4px 12px rgba(26, 95, 63, 0.12);
}

.register-form :deep(.el-input__wrapper.is-focus) {
  border-color: #2d8659;
  box-shadow: 
    0 0 0 3px rgba(45, 134, 89, 0.15),
    0 4px 12px rgba(26, 95, 63, 0.15);
}

.register-form :deep(.el-input__inner) {
  color: #2c3e50;
  font-size: 15px;
}

.register-form :deep(.el-input__inner::placeholder) {
  color: rgba(0, 0, 0, 0.4);
}

.register-form :deep(.el-input__prefix) {
  color: rgba(26, 95, 63, 0.6);
}

.register-form :deep(.el-input__suffix) {
  color: rgba(26, 95, 63, 0.6);
}

/* Error message styling */
.register-form :deep(.el-form-item__error) {
  color: #f56c6c;
  font-size: 12px;
}

/* Register button */
.register-button {
  width: 100%;
  height: 48px;
  margin-top: 8px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.05em;
  background: #2d8659;
  border: none;
  color: #ffffff;
  box-shadow: 0 4px 12px rgba(45, 134, 89, 0.3);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.register-button:hover {
  background: #35a368;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(45, 134, 89, 0.4);
}

.register-button:active {
  background: #267a4c;
  transform: translateY(0);
  box-shadow: 0 2px 8px rgba(45, 134, 89, 0.3);
}

/* Footer links */
.footer-links {
  text-align: center;
  margin-top: 20px;
}

.login-link {
  color: #2d8659;
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  transition: all 0.3s ease;
}

.login-link:hover {
  color: #1a5f3f;
  transform: translateX(-4px);
}

/* Decorative elements */
.decoration {
  position: absolute;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.08) 0%, transparent 70%);
  animation: float 20s ease-in-out infinite;
  pointer-events: none;
}

.decoration-1 {
  width: 400px;
  height: 400px;
  top: -100px;
  left: -100px;
  animation-delay: 0s;
}

.decoration-2 {
  width: 300px;
  height: 300px;
  bottom: -80px;
  right: -80px;
  animation-delay: -7s;
}

.decoration-3 {
  width: 200px;
  height: 200px;
  top: 50%;
  right: 10%;
  animation-delay: -14s;
}

@keyframes float {
  0%, 100% {
    transform: translate(0, 0) scale(1);
  }
  33% {
    transform: translate(30px, -30px) scale(1.1);
  }
  66% {
    transform: translate(-20px, 20px) scale(0.9);
  }
}

/* Responsive design */
@media (max-width: 640px) {
  .glass-card {
    width: 90%;
    padding: 36px 28px;
    border-radius: 20px;
    max-height: 95vh;
  }

  .system-title {
    font-size: 24px;
  }

  .motto {
    font-size: 12px;
  }

  .university-logo {
    width: calc(var(--logo-size, 120px) * 0.75);
    height: calc(var(--logo-size, 120px) * 0.75);
  }

  .register-form :deep(.el-form-item) {
    margin-bottom: 16px;
  }
}
</style>
