<template>
  <main class="entry">
    <section class="entry-visual" aria-labelledby="intro-title">
      <div class="entry-brand"><span><el-icon><Notebook /></el-icon></span>一笔</div>
      <div class="entry-intro">
        <h1 id="intro-title">把日常收支<br />理得清清楚楚</h1>
        <p>随手记账、管理多个资金账户，按月查看收支和预算。</p>
      </div>

      <div class="ledger-preview" aria-hidden="true">
        <div class="preview-heading"><span>本月收支</span><el-icon><DataAnalysis /></el-icon></div>
        <div class="preview-metrics">
          <div><small>收入</small><strong>¥ 8,680.00</strong></div>
          <div><small>支出</small><strong>¥ 3,265.50</strong></div>
        </div>
        <div class="preview-chart">
          <div v-for="(bars, index) in previewBars" :key="index" class="preview-pair">
            <i :style="{ height: bars[0] + '%' }"></i><i :style="{ height: bars[1] + '%' }"></i>
          </div>
        </div>
        <div class="preview-footer"><span>月度预算</span><strong>65%</strong></div>
        <div class="preview-progress"><i></i></div>
      </div>
    </section>

    <section class="entry-form" aria-labelledby="entry-title">
      <div class="entry-theme"><ThemeSwitcher /></div>
      <div class="form-content">
        <span class="form-mark"><el-icon><Notebook /></el-icon></span>
        <h2 id="entry-title">{{ registering ? '创建账号' : '登录一笔' }}</h2>
        <p class="form-intro">{{ registering ? '注册后即可使用默认的现金账户开始记账。' : '打开你的个人账本。' }}</p>

        <el-form
          :key="route.path"
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @submit.prevent="handleSubmit"
        >
          <el-form-item label="用户名" prop="username">
            <el-input v-model.trim="form.username" :prefix-icon="User" autocomplete="username" maxlength="20" :placeholder="registering ? '3–20 位字母、数字或下划线' : '输入用户名'" />
          </el-form-item>
          <el-form-item :label="registering ? '设置密码' : '密码'" prop="password">
            <el-input v-model="form.password" :prefix-icon="Lock" type="password" :autocomplete="registering ? 'new-password' : 'current-password'" :placeholder="registering ? '设置 6–20 位密码' : '输入密码'" show-password />
          </el-form-item>
          <el-form-item v-if="registering" label="确认密码" prop="confirm">
            <el-input v-model="form.confirm" :prefix-icon="Lock" type="password" autocomplete="new-password" placeholder="再次输入密码" show-password />
          </el-form-item>
          <el-button type="primary" native-type="submit" class="submit-button" :loading="loading">
            {{ registering ? '注册' : '登录' }}
          </el-button>
        </el-form>

        <p class="switch-mode">
          {{ registering ? '已有账号？' : '还没有账号？' }}
          <RouterLink :to="registering ? '/login' : '/register'" class="text-link">{{ registering ? '去登录' : '立即注册' }}</RouterLink>
        </p>
        <div v-if="demoMode && !registering" class="demo-actions">
          <el-button :icon="ArrowRight" :loading="demoLoading === 'demo'" :disabled="loading || demoLoading === 'admin'" @click="openDemo('demo')">体验演示账本</el-button>
          <el-button link type="primary" :loading="demoLoading === 'admin'" :disabled="loading || demoLoading === 'demo'" @click="openDemo('admin')">管理员演示</el-button>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, DataAnalysis, Lock, Notebook, User } from '@element-plus/icons-vue'
import ThemeSwitcher from '../components/ThemeSwitcher.vue'
import { register } from '../api/auth'
import { useUserStore } from '../stores/user'
import { demoMode } from '../utils/request'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const registering = computed(() => route.path === '/register')
const formRef = ref()
const loading = ref(false)
const demoLoading = ref('')
const form = reactive({ username: '', password: '', confirm: '' })
const previewBars = [[44, 25], [56, 39], [51, 27], [71, 50], [65, 42], [87, 54], [78, 41], [100, 61]]

const rules = computed(() => ({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    ...(registering.value ? [{ pattern: /^\w{3,20}$/, message: '请输入 3–20 位字母、数字或下划线', trigger: 'blur' }] : []),
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    ...(registering.value ? [{ min: 6, max: 20, message: '密码须为 6–20 位', trigger: 'blur' }] : []),
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: (_rule, value, callback) => callback(value === form.password ? undefined : new Error('两次输入的密码不一致')), trigger: 'blur' },
  ],
}))

watch(registering, () => {
  form.password = ''
  form.confirm = ''
})

async function handleSubmit() {
  if (loading.value || demoLoading.value || !await formRef.value.validate().catch(() => false)) return
  loading.value = true
  const credentials = { username: form.username, password: form.password }
  try {
    if (registering.value) {
      await register(credentials)
      ElMessage.success('注册成功，请登录')
      await router.push('/login')
    } else {
      await userStore.login(credentials)
      await router.push(userStore.isAdmin ? '/admin' : '/dashboard')
    }
  } catch {
    // 请求层会显示服务器返回的提示
  } finally {
    loading.value = false
  }
}

async function openDemo(username) {
  demoLoading.value = username
  try {
    await userStore.login({ username, password: 'demo123' })
    await router.push(userStore.isAdmin ? '/admin' : '/dashboard')
  } catch {
    // 请求层会显示服务器返回的提示
  } finally {
    demoLoading.value = ''
  }
}
</script>

<style scoped>
.entry { display: grid; grid-template-columns: minmax(0, 1.08fr) minmax(0, 1fr); min-height: 100dvh; padding: 14px; gap: 14px; background: var(--surface); }
.entry-visual { position: relative; overflow: hidden; isolation: isolate; min-height: 650px; display: flex; flex-direction: column; align-items: flex-start; padding: clamp(28px, 5vw, 77px); border-radius: 23px; background: var(--asset-gradient); color: var(--asset-ink); border: 1px solid var(--line); }
.entry-visual::before, .entry-visual::after { content: ''; position: absolute; z-index: -1; width: 650px; aspect-ratio: 1; border: 1px solid color-mix(in srgb, var(--asset-ink) 12%, transparent); border-radius: 50%; bottom: -365px; right: -205px; box-shadow: 0 0 0 34px color-mix(in srgb, var(--asset-ink) 4%, transparent), 0 0 0 74px color-mix(in srgb, var(--asset-ink) 3%, transparent); }
.entry-visual::after { right: -280px; bottom: -250px; }
.entry-brand { display: flex; align-items: center; gap: 12px; font-size: 22px; font-weight: 730; }
.entry-brand > span, .form-mark { display: grid; width: 42px; height: 42px; place-items: center; border-radius: 12px; font-size: 22px; }
.entry-brand > span { background: color-mix(in srgb, var(--surface) 46%, transparent); border: 1px solid var(--line); }
.entry-intro { margin: clamp(35px, 7vh, 86px) 0 28px; }
.entry-intro h1 { font-size: clamp(36px, 4.25vw, 67px); line-height: 1.16; letter-spacing: -.05em; }
.entry-intro p { margin-top: 16px; color: var(--asset-ink); font-size: 14px; line-height: 1.6; }
.ledger-preview { width: min(100%, 395px); margin: auto 0 0; padding: 18px 20px; background: var(--surface); color: var(--ink); border: 1px solid var(--line); border-radius: 16px; box-shadow: 0 15px 35px color-mix(in srgb, var(--asset-ink) 10%, transparent); }
.preview-heading, .preview-footer { display: flex; justify-content: space-between; align-items: center; font-size: 12px; font-weight: 700; }
.preview-heading .el-icon { color: var(--primary); font-size: 16px; }
.preview-metrics { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; margin-top: 12px; }
.preview-metrics > div { padding: 8px 10px; border-radius: 8px; background: var(--accent-soft); }
.preview-metrics > div + div { background: var(--income-soft); }
.preview-metrics small { display: block; font-size: 10px; color: var(--muted); margin-bottom: 3px; }
.preview-metrics strong { font-size: 15px; }
.preview-chart { display: grid; grid-template-columns: repeat(8, 1fr); gap: 10px; height: clamp(60px, 10vh, 103px); margin: 13px 0; background: repeating-linear-gradient(to top, var(--line) 0 1px, transparent 1px 25%); }
.preview-pair { display: flex; align-items: flex-end; justify-content: center; gap: 3px; }
.preview-pair i { width: 19%; min-width: 4px; border-radius: 4px 4px 0 0; background: var(--chart-income); }
.preview-pair i + i { background: var(--chart-expense); }
.preview-footer strong { color: var(--primary); }
.preview-progress { height: 5px; border-radius: 9px; background: var(--accent-soft); margin-top: 7px; }
.preview-progress i { display: block; height: 100%; width: 65%; border-radius: inherit; background: var(--chart-income); }
.entry-form { position: relative; display: grid; align-items: center; padding: 58px clamp(20px, 5vw, 78px) 32px; }
.entry-theme { position: absolute; top: 14px; right: 15px; }
.form-content { width: min(100%, 390px); margin: 0 auto; }
.form-mark { color: var(--primary); background: var(--accent-soft); margin-bottom: 19px; }
.form-content h2 { font-size: clamp(25px, 3vw, 34px); letter-spacing: -.04em; }
.form-intro { margin: 9px 0 26px; color: var(--muted); line-height: 1.5; }
.form-content :deep(.el-form-item__label) { font-weight: 650; font-size: 13px; }
.submit-button { width: 100%; margin-top: 8px; }
.switch-mode { text-align: center; color: var(--muted); margin-top: 20px; }
.demo-actions { display: flex; align-items: center; justify-content: center; flex-wrap: wrap; gap: 7px; margin-top: 22px; padding-top: 18px; border-top: 1px solid var(--line); }
.demo-actions .el-button + .el-button { margin-left: 0; }

@media (max-width: 760px) {
  .entry { display: flex; flex-direction: column; padding: 9px; gap: 0; }
  .entry-visual { min-height: auto; padding: 19px 23px; border-radius: 16px; }
  .entry-intro { margin: 18px 0 0; }
  .entry-intro h1 { font-size: 27px; }
  .entry-intro br, .ledger-preview { display: none; }
  .entry-intro p { margin-top: 8px; }
  .entry-form { padding-block: 60px 27px; }
  .form-mark { display: none; }
}
</style>
