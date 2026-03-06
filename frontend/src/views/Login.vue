<template>
  <div class="login-container">
    <!-- Background with gradient -->
    <div class="background-gradient"></div>
    
    <!-- Glassmorphism login card -->
    <div class="glass-card">
      <!-- Logo section -->
      <div class="logo-section">
        <img src="@/assets/logo.png" alt="北京林业大学" class="university-logo" />
        <h1 class="system-title">智慧教学平台</h1>
        <p class="motto">知山知水 · 树木树人</p>
      </div>

      <!-- Login form -->
      <el-form 
        :model="form" 
        :rules="rules" 
        ref="formRef" 
        @submit.prevent="handleLogin"
        class="login-form"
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
            placeholder="密码"
            size="large"
            :prefix-icon="Lock"
            show-password 
            @keyup.enter="handleLogin" 
          />
        </el-form-item>

        <el-button 
          type="primary" 
          @click="handleLogin" 
          :loading="loading" 
          size="large"
          class="login-button"
        >
          <span v-if="!loading">登录</span>
          <span v-else>登录中...</span>
        </el-button>

        <div class="footer-links">
          <el-link type="primary" @click="$router.push('/register')" class="register-link">
            教师注册 →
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
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const success = await userStore.login(form.username, form.password)
        if (success) {
          ElMessage.success('登录成功')
          router.push('/dashboard')
        }
      } catch (error) {
        const errorMessage = error.response?.data?.message || error.message || '登录失败，请检查用户名和密码'
        ElMessage.error(errorMessage)
        console.error('登录错误:', error)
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
  例如: --logo-size: 180px; (更大)
       --logo-size: 120px; (较小)
*/
:root {
  --logo-size: 160px;
}

.login-container {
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
  width: 480px;
  padding: 56px 48px;
  background: rgba(255, 255, 255, 0.12);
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
  margin-bottom: 40px;
}

.university-logo {
  width: var(--logo-size, 128px);
  height: var(--logo-size, 128px);
  margin-bottom: 20px;
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.15));
  animation: logoFloat 3s ease-in-out infinite;
}

@keyframes logoFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

.system-title {
  font-size: 32px;
  font-weight: 600;
  color: #ffffff;
  margin: 0 0 8px 0;
  letter-spacing: 0.02em;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.motto {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.85);
  margin: 0;
  letter-spacing: 0.1em;
  font-weight: 400;
}

/* Form styling */
.login-form {
  width: 100%;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.login-form :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.25);
  box-shadow: 
    0 2px 8px rgba(0, 0, 0, 0.08),
    inset 0 1px 0 rgba(255, 255, 255, 0.1);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.login-form :deep(.el-input__wrapper:hover) {
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.35);
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.22);
  border-color: rgba(255, 255, 255, 0.45);
  box-shadow: 
    0 0 0 3px rgba(255, 255, 255, 0.15),
    0 4px 12px rgba(0, 0, 0, 0.15);
}

.login-form :deep(.el-input__inner) {
  color: #ffffff;
  font-size: 15px;
}

.login-form :deep(.el-input__inner::placeholder) {
  color: rgba(255, 255, 255, 0.6);
}

.login-form :deep(.el-input__prefix) {
  color: rgba(255, 255, 255, 0.75);
}

.login-form :deep(.el-input__suffix) {
  color: rgba(255, 255, 255, 0.75);
}

/* Login button */
.login-button {
  width: 100%;
  height: 48px;
  margin-top: 8px;
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 0.05em;
  background: linear-gradient(135deg, #2d8659 0%, #1a5f3f 100%);
  border: 1px solid rgba(255, 255, 255, 0.25);
  box-shadow: 
    0 4px 12px rgba(0, 0, 0, 0.15),
    inset 0 1px 0 rgba(255, 255, 255, 0.15);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.login-button:hover {
  background: linear-gradient(135deg, #35925f 0%, #1e6d47 100%);
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.2);
}

.login-button:active {
  transform: translateY(0);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

/* Footer links */
.footer-links {
  text-align: center;
  margin-top: 24px;
}

.register-link {
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  transition: all 0.3s ease;
}

.register-link:hover {
  color: #ffffff;
  transform: translateX(4px);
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
    padding: 40px 32px;
    border-radius: 20px;
  }

  .system-title {
    font-size: 26px;
  }

  .motto {
    font-size: 13px;
  }

  .university-logo {
    width: calc(var(--logo-size, 128px) * 0.75);
    height: calc(var(--logo-size, 128px) * 0.75);
  }
}
</style>


