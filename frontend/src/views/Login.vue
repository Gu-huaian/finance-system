<template>
  <div class="login-page">
    <div class="login-left">
      <div class="deco deco-1"></div>
      <div class="deco deco-2"></div>
      <div class="login-brand">
        <div class="brand-logo">
          <el-icon :size="44"><Wallet /></el-icon>
        </div>
        <h1>个人记账理财系统</h1>
        <p class="slogan">让每一笔收支都清晰可见</p>
        <ul class="feature-list">
          <li>
            <el-icon><Tickets /></el-icon>
            <span>随手记账，分类明细一目了然</span>
          </li>
          <li>
            <el-icon><Money /></el-icon>
            <span>月度预算，超支自动提醒</span>
          </li>
          <li>
            <el-icon><TrendCharts /></el-icon>
            <span>可视化统计，洞察资金流向</span>
          </li>
        </ul>
      </div>
      <div class="brand-footer">个人记账理财 · 一站式记账方案</div>
    </div>
    <div class="login-right">
      <div class="login-card">
        <div class="card-head">
          <h2 class="login-title">账号登录</h2>
          <p class="login-sub">欢迎回来，请输入您的账号信息</p>
        </div>
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          size="large"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入用户名"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <div class="login-options">
            <el-checkbox v-model="remember">记住账号</el-checkbox>
            <el-link type="primary" :underline="false" @click="handleForgot">
              忘记密码？
            </el-link>
          </div>
          <el-form-item>
            <el-button
              type="primary"
              class="login-btn"
              :loading="loading"
              @click="handleLogin"
            >
              登 录
            </el-button>
          </el-form-item>
          <div class="login-register">
            还没有账号？
            <el-link type="primary" :underline="false" @click="handleRegister">
              立即注册
            </el-link>
          </div>
        </el-form>
        <div class="card-footer">个人记账理财系统 · 让每一笔收支都清晰可见</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Wallet, Tickets, Money, TrendCharts } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref(null)
const loading = ref(false)
const remember = ref(true)

const form = reactive({
  username: '',
  password: '',
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

function handleForgot() {
  ElMessage.info('找回密码功能开发中，请联系管理员')
}

function handleRegister() {
  ElMessage.info('注册功能开发中，敬请期待')
}

async function handleLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } catch (e) {
    // 错误提示已由拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  height: 100vh;
  background: #f5f7fa;
}

.login-left {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 46%;
  background: linear-gradient(160deg, #001529 0%, #003a5c 100%);
  overflow: hidden;
}

.login-left::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(rgba(255, 255, 255, 0.06) 1px, transparent 1px);
  background-size: 28px 28px;
  pointer-events: none;
}

.deco {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.deco-1 {
  top: -120px;
  right: -100px;
  width: 320px;
  height: 320px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: radial-gradient(circle, rgba(64, 158, 255, 0.18) 0%, transparent 70%);
}

.deco-2 {
  bottom: -140px;
  left: -120px;
  width: 380px;
  height: 380px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: radial-gradient(circle, rgba(64, 158, 255, 0.12) 0%, transparent 70%);
}

.login-brand {
  position: relative;
  max-width: 380px;
  color: #fff;
}

.brand-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 84px;
  height: 84px;
  margin: 0 auto 24px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.18);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.2);
}

.login-brand h1 {
  margin: 0 0 10px;
  font-size: 28px;
  font-weight: 600;
  letter-spacing: 1px;
  text-align: center;
}

.slogan {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.65);
  text-align: center;
  letter-spacing: 1px;
}

.feature-list {
  margin: 36px 0 0;
  padding: 0;
  list-style: none;
}

.feature-list li {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.85);
}

.feature-list .el-icon {
  flex-shrink: 0;
  color: #79bbff;
}

.brand-footer {
  position: absolute;
  bottom: 28px;
  width: 100%;
  text-align: center;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.3);
  letter-spacing: 1px;
}

.login-right {
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  width: 54%;
  background: linear-gradient(160deg, #e8f1fb 0%, #dbe9fa 55%, #cfe1f7 100%);
  overflow: hidden;
}

.login-right::before {
  content: '';
  position: absolute;
  top: -120px;
  right: -80px;
  width: 360px;
  height: 360px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(64, 158, 255, 0.16) 0%, transparent 70%);
  pointer-events: none;
}

.login-right::after {
  content: '';
  position: absolute;
  bottom: -140px;
  left: -100px;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(0, 60, 120, 0.1) 0%, transparent 70%);
  pointer-events: none;
}

.login-card {
  position: relative;
  z-index: 2;
  width: 380px;
  padding: 40px 36px 24px;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 16px 48px rgba(0, 21, 41, 0.16);
}

.card-head {
  margin-bottom: 28px;
}

.login-title {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 600;
  color: #001529;
  text-align: center;
}

.login-sub {
  margin: 0;
  font-size: 13px;
  color: #909399;
  text-align: center;
}

.login-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 0 0 18px;
}

.login-btn {
  width: 100%;
  background: #001529;
  border-color: #001529;
}

.login-btn:hover,
.login-btn:focus {
  background: #003a5c;
  border-color: #003a5c;
}

.login-register {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 13px;
  color: #909399;
}

.card-footer {
  margin-top: 28px;
  padding-top: 16px;
  border-top: 1px solid #f0f2f5;
  font-size: 12px;
  color: #c0c4cc;
  text-align: center;
}
</style>