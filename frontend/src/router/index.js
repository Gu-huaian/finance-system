import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '../utils/request'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '首页概览' },
      },
      {
        path: 'bills',
        name: 'Bills',
        component: () => import('../views/Bills.vue'),
        meta: { title: '记账管理' },
      },
      {
        path: 'accounts',
        name: 'Accounts',
        component: () => import('../views/Accounts.vue'),
        meta: { title: '账户管理' },
      },
      {
        path: 'categories',
        name: 'Categories',
        component: () => import('../views/Categories.vue'),
        meta: { title: '分类管理' },
      },
      {
        path: 'budgets',
        name: 'Budgets',
        component: () => import('../views/Budgets.vue'),
        meta: { title: '预算管理' },
      },
      {
        path: 'statistics',
        name: 'Statistics',
        component: () => import('../views/Statistics.vue'),
        meta: { title: '统计分析' },
      },
      {
        path: 'ai',
        name: 'Ai',
        component: () => import('../views/Ai.vue'),
        meta: { title: 'AI 智能记账' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫：未登录跳转登录页
router.beforeEach((to) => {
  document.title = to.meta.title
    ? `${to.meta.title} - 个人记账理财系统`
    : '个人记账理财系统'
  if (to.path !== '/login' && !getToken()) {
    return { path: '/login' }
  }
  if (to.path === '/login' && getToken()) {
    return { path: '/dashboard' }
  }
})

export default router