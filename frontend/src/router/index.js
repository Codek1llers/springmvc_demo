import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    meta: { requiresAuth: true },
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue')
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue')
      },
      {
        path: 'change-password',
        name: 'ChangePassword',
        component: () => import('@/views/ChangePassword.vue')
      },
      {
        path: 'users',
        name: 'UserList',
        component: () => import('@/views/UserList.vue')
      },
      {
        path: 'batch-import',
        name: 'BatchImport',
        component: () => import('@/views/BatchImport.vue')
      },
      {
        path: 'classes',
        name: 'ClassList',
        component: () => import('@/views/class/ClassList.vue')
      },
      {
        path: 'classes/create',
        name: 'CreateClass',
        component: () => import('@/views/class/CreateClass.vue')
      },
      {
        path: 'classes/:id',
        name: 'ClassDetail',
        component: () => import('@/views/class/ClassDetail.vue')
      },
      {
        path: 'classes/:id/edit',
        name: 'EditClass',
        component: () => import('@/views/class/EditClass.vue')
      },
      {
        path: 'courses',
        name: 'CourseList',
        component: () => import('@/views/course/CourseList.vue')
      },
      {
        path: 'courses/create',
        name: 'CreateCourse',
        component: () => import('@/views/course/CourseForm.vue')
      },
      {
        path: 'courses/:id',
        name: 'CourseDetail',
        component: () => import('@/views/course/CourseDetail.vue')
      },
      {
        path: 'courses/:id/edit',
        name: 'EditCourse',
        component: () => import('@/views/course/CourseForm.vue')
      },
      {
        path: 'courses/:id/resources',
        name: 'CourseResources',
        component: () => import('@/views/course/CourseResources.vue')
      },
      {
        path: 'courses/:id/add-class',
        name: 'AddClassToCourse',
        component: () => import('@/views/course/AddClassToCourse.vue')
      },
      {
        path: 'assignments',
        name: 'AssignmentList',
        component: () => import('@/views/assignment/AssignmentList.vue')
      },
      {
        path: 'assignments/create',
        name: 'AssignmentCreate',
        component: () => import('@/views/assignment/AssignmentCreate.vue')
      },
      {
        path: 'assignments/:id',
        name: 'AssignmentDetail',
        component: () => import('@/views/assignment/AssignmentDetail.vue')
      },
      {
        path: 'assignments/:id/submit',
        name: 'AssignmentSubmit',
        component: () => import('@/views/assignment/AssignmentSubmit.vue')
      },
      {
        path: 'assignments/:id/grade',
        name: 'AssignmentGrade',
        component: () => import('@/views/assignment/AssignmentGrade.vue')
      },
      {
        path: 'assignments/:id/grade/:submissionId',
        name: 'AssignmentGradeSubmission',
        component: () => import('@/views/assignment/AssignmentGrade.vue')
      },
      {
        path: 'questions',
        name: 'QuestionList',
        component: () => import('@/views/question/QuestionList.vue')
      },
      {
        path: 'questions/import',
        name: 'QuestionImport',
        component: () => import('@/views/question/QuestionImport.vue')
      },
      {
        path: 'exams',
        name: 'ExamList',
        component: () => import('@/views/exam/ExamList.vue')
      },
      {
        path: 'exams/create',
        name: 'ExamCreate',
        component: () => import('@/views/exam/ExamCreate.vue')
      },
      {
        path: 'exams/:id',
        name: 'ExamDetail',
        component: () => import('@/views/exam/ExamDetail.vue')
      },
      {
        path: 'exams/:id/take',
        name: 'ExamTake',
        component: () => import('@/views/exam/ExamTake.vue')
      },
      {
        path: 'exams/:id/results',
        name: 'ExamResults',
        component: () => import('@/views/exam/ExamResults.vue')
      },
      {
        path: 'exams/:examId/results/:resultId/grade',
        name: 'ExamGrade',
        component: () => import('@/views/exam/ExamGrade.vue')
      },
      {
        path: 'experiments',
        name: 'ExperimentList',
        component: () => import('@/views/experiment/ExperimentList.vue')
      },
      {
        path: 'experiments/create',
        name: 'ExperimentCreate',
        component: () => import('@/views/experiment/ExperimentCreate.vue')
      },
      {
        path: 'experiments/:id',
        name: 'ExperimentDetail',
        component: () => import('@/views/experiment/ExperimentDetail.vue')
      },
      {
        path: 'experiments/:id/edit',
        name: 'ExperimentEdit',
        component: () => import('@/views/experiment/ExperimentCreate.vue')
      },
      {
        path: 'experiments/:id/submit',
        name: 'ExperimentSubmit',
        component: () => import('@/views/experiment/ExperimentSubmit.vue')
      }
        // 其他功能路由已移除，后续逐步添加
      // 后端接口已保留，可以随时添加前端页面
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  if (to.meta.requiresAuth && !userStore.token) {
    next('/login')
  } else {
    next()
  }
})

export default router

