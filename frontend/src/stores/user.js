import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(JSON.parse(localStorage.getItem('user') || 'null'))

  const login = async (username, password) => {
    try {
      const response = await api.post('/auth/login', { username, password })
      if (response.data.code === 200) {
        // 后端返回的数据结构：{ accessToken, refreshToken, user }
        const data = response.data.data
        token.value = data.accessToken
        user.value = data.user
        localStorage.setItem('token', token.value)
        localStorage.setItem('user', JSON.stringify(user.value))
        return true
      } else {
        // 返回错误信息
        throw new Error(response.data.message || '登录失败')
      }
    } catch (error) {
      // 抛出错误，让调用者处理
      throw error
    }
  }

  const logout = () => {
    token.value = ''
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  const isTeacher = () => {
    return user.value?.role === 'TEACHER'
  }

  const isStudent = () => {
    return user.value?.role === 'STUDENT'
  }

  const isAdmin = () => {
    return user.value?.role === 'ADMIN'
  }

  return {
    token,
    user,
    login,
    logout,
    isTeacher,
    isStudent,
    isAdmin
  }
})


