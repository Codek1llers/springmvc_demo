<template>
  <el-container class="layout-container">
    <!-- Sidebar with glassmorphism -->
    <el-aside width="240px" class="glass-sidebar">
      <div class="logo-section">
        <img src="@/assets/logo.png" alt="BJFU" class="sidebar-logo" />
        <h3 class="sidebar-title">智慧教学平台</h3>
        <div class="motto-small">知山知水 · 树木树人</div>
      </div>
      
      <el-menu
        :default-active="activeMenu"
        router
        class="glass-menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><House /></el-icon>
          <span>首页</span>
        </el-menu-item>
        
        <el-menu-item index="/users" v-if="userStore.isAdmin() || userStore.isTeacher()">
          <el-icon><UserFilled /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        
        <el-menu-item index="/classes" v-if="userStore.isTeacher() || userStore.isAdmin()">
          <el-icon><Collection /></el-icon>
          <span>班级管理</span>
        </el-menu-item>
        
        <el-menu-item index="/courses">
          <el-icon><Reading /></el-icon>
          <span>{{ userStore.isStudent() ? '我的课程' : '课程管理' }}</span>
        </el-menu-item>
        
        <el-menu-item index="/assignments">
          <el-icon><Document /></el-icon>
          <span>作业管理</span>
        </el-menu-item>
        
        <el-menu-item index="/questions" v-if="userStore.isTeacher() || userStore.isAdmin()">
          <el-icon><EditPen /></el-icon>
          <span>题库管理</span>
        </el-menu-item>
        
        <el-menu-item index="/exams">
          <el-icon><Notebook /></el-icon>
          <span>考试管理</span>
        </el-menu-item>
        
        <el-menu-item index="/experiments">
          <el-icon><Monitor /></el-icon>
          <span>实验管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="main-container">
      <!-- Glass header -->
      <el-header class="glass-header">
        <div class="header-content">
          <div class="breadcrumb">
            <span class="current-page">{{ currentPageName }}</span>
          </div>
          
          <div class="header-right">
            <el-dropdown @command="handleCommand" trigger="click">
              <div class="user-profile">
                <div class="avatar">
                  <el-icon><User /></el-icon>
                </div>
                <span class="username">{{ userStore.user?.realName || userStore.user?.username }}</span>
                <el-icon class="arrow"><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu class="glass-dropdown">
                  <el-dropdown-item command="profile">
                    <el-icon><User /></el-icon>
                    <span>个人信息</span>
                  </el-dropdown-item>
                  <el-dropdown-item command="logout" divided>
                    <el-icon><SwitchButton /></el-icon>
                    <span>退出登录</span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-header>

      <!-- Main content area -->
      <el-main class="glass-main">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { 
  House, User, ArrowDown, UserFilled, Reading, Document,
  Collection, EditPen, Notebook, Monitor, SwitchButton
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

const currentPageName = computed(() => {
  const routeMap = {
    '/dashboard': '首页',
    '/users': '用户管理',
    '/classes': '班级管理',
    '/courses': userStore.isStudent() ? '我的课程' : '课程管理',
    '/assignments': '作业管理',
    '/questions': '题库管理',
    '/exams': '考试管理',
    '/experiments': '实验管理',
    '/profile': '个人信息'
  }
  
  for (const [path, name] of Object.entries(routeMap)) {
    if (route.path.startsWith(path)) {
      return name
    }
  }
  
  return '智慧教学平台'
})

const handleCommand = (command) => {
  if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  } else if (command === 'profile') {
    router.push('/profile')
  }
}
</script>

<style scoped>
/* 
  侧边栏校徽尺寸自定义变量
  修改下面的 --sidebar-logo-size 值即可调整校徽大小
  例如: --sidebar-logo-size: 80px; (更大)
       --sidebar-logo-size: 56px; (较小)
*/
:root {
  --sidebar-logo-size: 72px;
}

.layout-container {
  height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #e9ecef 100%);
  overflow: hidden;
}

/* Glass Sidebar */
.glass-sidebar {
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
  border-right: 1px solid rgba(26, 95, 63, 0.1);
  box-shadow: 4px 0 24px rgba(26, 95, 63, 0.08);
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.logo-section {
  padding: 32px 24px 24px;
  text-align: center;
  border-bottom: 1px solid rgba(26, 95, 63, 0.1);
  background: rgba(26, 95, 63, 0.03);
}

.sidebar-logo {
  width: var(--sidebar-logo-size, 64px);
  height: var(--sidebar-logo-size, 64px);
  margin-bottom: 12px;
  filter: drop-shadow(0 2px 8px rgba(26, 95, 63, 0.15));
}

.sidebar-title {
  margin: 0 0 4px 0;
  font-size: 18px;
  font-weight: 600;
  color: #1a5f3f;
  letter-spacing: 0.02em;
}

.motto-small {
  font-size: 11px;
  color: rgba(26, 95, 63, 0.65);
  letter-spacing: 0.08em;
  font-weight: 400;
}

/* Glass Menu */
.glass-menu {
  flex: 1;
  border: none;
  background: transparent;
  padding: 16px 12px;
  overflow-y: auto;
}

.glass-menu::-webkit-scrollbar {
  width: 4px;
}

.glass-menu::-webkit-scrollbar-thumb {
  background: rgba(26, 95, 63, 0.2);
  border-radius: 2px;
}

.glass-menu :deep(.el-menu-item) {
  height: 48px;
  line-height: 48px;
  margin-bottom: 4px;
  border-radius: 12px;
  color: #495057;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  background: transparent;
}

.glass-menu :deep(.el-menu-item:hover) {
  background: rgba(26, 95, 63, 0.08);
  color: #1a5f3f;
}

.glass-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(26, 95, 63, 0.15) 0%, rgba(45, 134, 89, 0.15) 100%);
  color: #1a5f3f;
  font-weight: 600;
  box-shadow: inset 3px 0 0 #1a5f3f;
}

.glass-menu :deep(.el-icon) {
  font-size: 18px;
  margin-right: 12px;
  color: inherit;
}

/* Main Container */
.main-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
}

/* Glass Header */
.glass-header {
  height: 72px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(16px) saturate(180%);
  -webkit-backdrop-filter: blur(16px) saturate(180%);
  border-bottom: 1px solid rgba(26, 95, 63, 0.08);
  box-shadow: 0 2px 16px rgba(26, 95, 63, 0.06);
  padding: 0 32px;
  display: flex;
  align-items: center;
}

.header-content {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.breadcrumb {
  display: flex;
  align-items: center;
}

.current-page {
  font-size: 20px;
  font-weight: 600;
  color: #1a5f3f;
  letter-spacing: 0.01em;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  border-radius: 12px;
  background: rgba(26, 95, 63, 0.06);
  cursor: pointer;
  transition: all 0.3s ease;
}

.user-profile:hover {
  background: rgba(26, 95, 63, 0.12);
  transform: translateY(-1px);
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #2d8659 0%, #1a5f3f 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 18px;
}

.username {
  font-size: 14px;
  font-weight: 500;
  color: #1a5f3f;
}

.arrow {
  font-size: 12px;
  color: rgba(26, 95, 63, 0.6);
  transition: transform 0.3s ease;
}

.user-profile:hover .arrow {
  transform: translateY(2px);
}

/* Glass Dropdown */
.glass-dropdown {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(16px);
  border: 1px solid rgba(26, 95, 63, 0.1);
  box-shadow: 0 8px 32px rgba(26, 95, 63, 0.15);
  border-radius: 12px;
  padding: 8px;
}

.glass-dropdown :deep(.el-dropdown-menu__item) {
  border-radius: 8px;
  padding: 10px 16px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #495057;
  transition: all 0.2s ease;
}

.glass-dropdown :deep(.el-dropdown-menu__item:hover) {
  background: rgba(26, 95, 63, 0.08);
  color: #1a5f3f;
}

/* Glass Main */
.glass-main {
  flex: 1;
  padding: 24px;
  overflow-y: auto;
  background: transparent;
}

.glass-main::-webkit-scrollbar {
  width: 8px;
}

.glass-main::-webkit-scrollbar-thumb {
  background: rgba(26, 95, 63, 0.2);
  border-radius: 4px;
}

.glass-main::-webkit-scrollbar-thumb:hover {
  background: rgba(26, 95, 63, 0.3);
}

/* Page Transitions */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(16px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-16px);
}

/* Responsive */
@media (max-width: 768px) {
  .glass-sidebar {
    width: 200px !important;
  }

  .sidebar-logo {
    width: calc(var(--sidebar-logo-size, 64px) * 0.8);
    height: calc(var(--sidebar-logo-size, 64px) * 0.8);
  }

  .sidebar-title {
    font-size: 16px;
  }

  .glass-header {
    padding: 0 16px;
  }

  .glass-main {
    padding: 16px;
  }
}
</style>
