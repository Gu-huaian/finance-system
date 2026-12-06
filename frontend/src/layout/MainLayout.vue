<template>
  <el-container class="main-layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <el-icon :size="24" color="#409EFF"><Wallet /></el-icon>
        <span>个人记账</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        class="side-menu"
        background-color="#001529"
        text-color="rgba(255, 255, 255, 0.65)"
        active-text-color="#ffffff"
        router
      >
        <el-menu-item
          v-for="item in menus"
          :key="item.path"
          :index="item.path"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="right">
      <el-header class="header" height="56px">
        <div class="header-title">{{ currentTitle }}</div>
        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user-info">
            <el-avatar :size="32">
              {{ nicknameChar }}
            </el-avatar>
            <span class="nickname">{{ nickname }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">
                退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  Wallet,
  Tickets,
  CollectionTag,
  Money,
  TrendCharts,
  MagicStick,
  DataAnalysis,
  ArrowDown,
} from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const menus = [
  { path: '/dashboard', title: '首页概览', icon: TrendCharts },
  { path: '/bills', title: '记账管理', icon: Tickets },
  { path: '/accounts', title: '账户管理', icon: Wallet },
  { path: '/categories', title: '分类管理', icon: CollectionTag },
  { path: '/budgets', title: '预算管理', icon: Money },
  { path: '/statistics', title: '统计分析', icon: DataAnalysis },
  { path: '/ai', title: 'AI 智能记账', icon: MagicStick },
]

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta.title || '')
const nickname = computed(() => userStore.nickname)
const nicknameChar = computed(() => userStore.nicknameChar)

function handleCommand(command) {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
      .then(() => {
        userStore.logout()
        router.push('/login')
      })
      .catch(() => {})
  }
}
</script>

<style scoped>
.main-layout {
  height: 100vh;
}

.aside {
  display: flex;
  flex-direction: column;
  background: #001529;
}

.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 56px;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
}

.side-menu {
  flex: 1;
  border-right: none;
}

.right {
  height: 100vh;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.nickname {
  font-size: 14px;
  color: #303133;
}

.content {
  background: #f5f7fa;
}
</style>