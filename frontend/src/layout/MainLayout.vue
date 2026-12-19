<template>
  <div class="app-shell">
    <aside class="sidebar">
      <RouterLink class="brand" to="/dashboard" aria-label="一笔，返回财务总览">
        <span class="brand-mark"><el-icon><Notebook /></el-icon></span>
        <span class="brand-name">一笔<small>个人记账</small></span>
      </RouterLink>

      <nav class="navigation" aria-label="主导航">
        <div v-for="group in groups" :key="group.name" class="nav-group">
          <p>{{ group.name }}</p>
          <RouterLink v-for="item in group.items" :key="item.path" :to="item.path" class="nav-item" :title="item.title">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </RouterLink>
        </div>
      </nav>

      <div class="sidebar-bottom">
        <RouterLink v-if="userStore.isAdmin" class="nav-item" to="/admin" title="系统管理">
          <el-icon><Setting /></el-icon><span>系统管理</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/profile" title="个人中心">
          <el-icon><User /></el-icon><span>个人中心</span>
        </RouterLink>
        <p v-if="demoMode" class="demo-indicator" title="演示模式"><i></i><span>演示模式</span></p>
      </div>
    </aside>

    <div class="workspace">
      <header class="topbar">
        <div class="breadcrumb">
          <span>我的账本</span><el-icon><ArrowRight /></el-icon><strong>{{ route.meta.title }}</strong>
        </div>
        <div class="topbar-actions">
          <ThemeSwitcher />
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="user-button" type="button" aria-label="账号菜单">
              <span class="avatar">{{ userStore.nicknameChar }}</span>
              <span class="user-name">{{ userStore.nickname }}</span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="workspace-content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { ArrowDown, ArrowRight, CollectionTag, DataAnalysis, Grid, MagicStick, Money, Notebook, Setting, Tickets, User, Wallet } from '@element-plus/icons-vue'
import ThemeSwitcher from '../components/ThemeSwitcher.vue'
import { useUserStore } from '../stores/user'
import { demoMode } from '../utils/request'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const groups = [
  { name: '账本', items: [
    { path: '/dashboard', title: '财务总览', icon: Grid },
    { path: '/bills', title: '账单明细', icon: Tickets },
    { path: '/ai', title: 'AI 智能记账', icon: MagicStick },
  ] },
  { name: '财务管理', items: [
    { path: '/accounts', title: '账户管理', icon: Wallet },
    { path: '/categories', title: '分类管理', icon: CollectionTag },
    { path: '/budgets', title: '预算管理', icon: Money },
    { path: '/statistics', title: '统计分析', icon: DataAnalysis },
  ] },
]

async function handleCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  const confirmed = await ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
    confirmButtonText: '退出登录',
    cancelButtonText: '取消',
  }).catch(() => false)
  if (confirmed) {
    userStore.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.app-shell { display: grid; grid-template-columns: 218px minmax(0, 1fr); min-height: 100dvh; }
.sidebar { position: sticky; top: 0; height: 100dvh; background: var(--surface); border-right: 1px solid var(--line); display: flex; flex-direction: column; padding: 25px 15px 17px; }
.brand { display: flex; align-items: center; gap: 11px; margin: 0 9px 35px; width: fit-content; }
.brand-mark { display: grid; place-items: center; color: var(--on-primary); background: var(--primary); border-radius: 11px; width: 40px; height: 40px; font-size: 22px; }
.brand-name { font-size: 21px; font-weight: 750; line-height: 1; }
.brand-name small { display: block; margin-top: 6px; font-size: 10px; font-weight: 600; letter-spacing: .12em; color: var(--muted); }
.navigation { display: grid; gap: 23px; overflow-y: auto; scrollbar-width: thin; }
.nav-group { display: grid; gap: 4px; }
.nav-group p { color: var(--muted); font-size: 11px; font-weight: 650; margin: 0 12px 5px; letter-spacing: .09em; }
.nav-item { position: relative; display: flex; align-items: center; gap: 11px; min-height: 42px; border-radius: 9px; padding: 0 12px; font-size: 13px; color: var(--text); font-weight: 580; white-space: nowrap; }
.nav-item .el-icon { font-size: 17px; }
.nav-item:hover { background: var(--surface-subtle); color: var(--primary); }
.nav-item.router-link-exact-active { color: var(--primary); background: var(--accent-soft); font-weight: 700; }
.nav-item.router-link-exact-active::after { content: ''; position: absolute; right: 11px; width: 5px; height: 5px; background: var(--primary); border-radius: 50%; }
.sidebar-bottom { margin-top: auto; padding-top: 10px; }
.demo-indicator { display: flex; align-items: center; gap: 8px; padding: 15px 12px 0; margin-top: 10px; border-top: 1px solid var(--line); font-size: 11px; color: var(--muted); }
.demo-indicator i { background: var(--income); width: 6px; height: 6px; flex: none; border-radius: 50%; }
.workspace { min-width: 0; }
.topbar { min-height: 65px; display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 0 clamp(20px, 3vw, 42px); border-bottom: 1px solid var(--line); background: var(--surface); }
.topbar-actions { display: flex; gap: 14px; align-items: center; }
.breadcrumb { display: flex; align-items: center; gap: 10px; color: var(--muted); font-size: 13px; }
.breadcrumb strong { font-weight: 650; color: var(--ink); }
.breadcrumb .el-icon { font-size: 11px; }
.user-button { display: flex; align-items: center; gap: 9px; padding: 4px 0 4px 4px; background: transparent; color: var(--muted); border: 0; cursor: pointer; }
.avatar { display: grid; place-items: center; width: 33px; height: 33px; border-radius: 50%; background: var(--accent-soft); color: var(--primary); font-weight: 700; }
.user-name { color: var(--ink); font-weight: 620; overflow: hidden; text-overflow: ellipsis; max-width: 130px; white-space: nowrap; }
.workspace-content { max-width: 1680px; margin: 0 auto; padding: 27px clamp(20px, 3vw, 42px) 40px; }

@media (max-width: 980px) { .app-shell { grid-template-columns: 176px minmax(0, 1fr); } }
@media (max-width: 760px) {
  .app-shell { grid-template-columns: 59px minmax(0, 1fr); }
  .sidebar { padding-inline: 7px; align-items: stretch; }
  .brand { margin-inline: auto; }
  .brand-name, .nav-item span, .nav-group p, .demo-indicator span, .nav-item.router-link-exact-active::after { display: none; }
  .nav-item, .demo-indicator { justify-content: center; padding-inline: 0; }
  .navigation { gap: 14px; }
  .topbar { min-height: 58px; padding-inline: 13px; }
  .workspace-content { padding: 20px 13px 28px; }
}
@media (max-width: 430px) {
  .user-name, .breadcrumb > span, .breadcrumb .el-icon { display: none; }
  .topbar-actions { gap: 6px; }
}
</style>
