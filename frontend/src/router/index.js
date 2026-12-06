import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '../utils/request'
import { useUserStore } from '../stores/user'

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue'), meta: { title: '登录', public: true } },
  { path: '/register', name: 'Register', component: () => import('../views/Login.vue'), meta: { title: '注册', public: true } },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '财务总览' } },
      { path: 'bills', name: 'Bills', component: () => import('../views/Bills.vue'), meta: { title: '账单明细' } },
      { path: 'accounts', name: 'Accounts', component: () => import('../views/Accounts.vue'), meta: { title: '账户管理' } },
      { path: 'categories', name: 'Categories', component: () => import('../views/Categories.vue'), meta: { title: '分类管理' } },
      { path: 'budgets', name: 'Budgets', component: () => import('../views/Budgets.vue'), meta: { title: '预算管理' } },
      { path: 'statistics', name: 'Statistics', component: () => import('../views/Statistics.vue'), meta: { title: '统计分析' } },
      { path: 'ai', name: 'Ai', component: () => import('../views/Ai.vue'), meta: { title: 'AI 智能记账' } },
      { path: 'profile', name: 'Profile', component: () => import('../views/Profile.vue'), meta: { title: '个人中心' } },
      { path: 'admin', name: 'Admin', component: () => import('../views/Admin.vue'), meta: { title: '系统管理', admin: true } },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to) => {
  document.title = to.meta.title + ' · 一笔'
  const token = getToken()
  if (!to.meta.public && !token) return '/login'
  if (to.meta.public && token) return useUserStore().isAdmin ? '/admin' : '/dashboard'
  if (to.meta.admin && !useUserStore().isAdmin) return '/dashboard'
})

export default router
