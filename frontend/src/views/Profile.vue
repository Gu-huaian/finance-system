<template>
  <div>
    <PageHeading title="个人中心" description="维护个人资料和登录密码。" />
    <div class="profile-grid">
      <el-card shadow="never" v-loading="loading">
        <template #header><h2>个人资料</h2></template>
        <el-form ref="profileForm" :model="form" :rules="profileRules" label-position="top" @submit.prevent="saveProfile">
          <el-form-item label="用户名"><el-input :model-value="userStore.userInfo.username" disabled /></el-form-item>
          <el-form-item label="昵称" prop="nickname"><el-input v-model.trim="form.nickname" maxlength="50" placeholder="输入昵称" /></el-form-item>
          <el-form-item label="电子邮箱" prop="email"><el-input v-model.trim="form.email" type="email" autocomplete="email" placeholder="输入电子邮箱" /></el-form-item>
          <el-form-item label="手机号" prop="phone"><el-input v-model.trim="form.phone" type="tel" autocomplete="tel" maxlength="20" placeholder="输入手机号" /></el-form-item>
          <el-button type="primary" native-type="submit" :loading="saving" :disabled="loading || !loaded">保存资料</el-button>
        </el-form>
        <el-button v-if="!loading && !loaded" class="retry-button" @click="loadProfile">重新加载</el-button>
      </el-card>
      <el-card shadow="never">
        <template #header><h2>修改密码</h2></template>
        <p class="password-note">修改成功后需要使用新密码重新登录。</p>
        <el-form ref="passwordForm" :model="passwords" :rules="passwordRules" label-position="top" @submit.prevent="savePassword">
          <el-form-item label="原密码" prop="oldPassword"><el-input v-model="passwords.oldPassword" type="password" autocomplete="current-password" show-password /></el-form-item>
          <el-form-item label="新密码" prop="newPassword"><el-input v-model="passwords.newPassword" type="password" autocomplete="new-password" placeholder="设置 6–20 位密码" show-password /></el-form-item>
          <el-form-item label="确认新密码" prop="confirm"><el-input v-model="passwords.confirm" type="password" autocomplete="new-password" show-password /></el-form-item>
          <el-button type="primary" native-type="submit" :loading="changing">更新密码</el-button>
        </el-form>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeading from '../components/PageHeading.vue'
import { getUserInfo, updateUserInfo, changePassword } from '../api/auth'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const form = reactive({ nickname: '', email: '', phone: '' })
const passwords = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const profileForm = ref()
const passwordForm = ref()
const loading = ref(false)
const loaded = ref(false)
const saving = ref(false)
const changing = ref(false)

const profileRules = {
  email: [{ type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }],
  phone: [{ pattern: /^[+\d][\d -]{5,19}$/, message: '请输入有效的手机号', trigger: 'blur' }],
}
const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ required: true, min: 6, max: 20, message: '请输入 6–20 位新密码', trigger: 'blur' }],
  confirm: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: (_rule, value, callback) => callback(value === passwords.newPassword ? undefined : new Error('两次输入的密码不一致')), trigger: 'blur' },
  ],
}

async function loadProfile() {
  loading.value = true
  try {
    const info = await getUserInfo()
    for (const field of Object.keys(form)) form[field] = info[field] || ''
    userStore.setUserInfo({ ...userStore.userInfo, ...info })
    loaded.value = true
  } catch {
    loaded.value = false
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (saving.value || !loaded.value || !await profileForm.value.validate().catch(() => false)) return
  saving.value = true
  try {
    await updateUserInfo({ ...form })
    userStore.setUserInfo({ ...userStore.userInfo, ...form })
    ElMessage.success('资料已保存')
  } catch {
    // 请求层会显示服务器返回的提示
  } finally {
    saving.value = false
  }
}

async function savePassword() {
  if (changing.value || !await passwordForm.value.validate().catch(() => false)) return
  changing.value = true
  try {
    await changePassword({ oldPassword: passwords.oldPassword, newPassword: passwords.newPassword })
    userStore.logout()
    ElMessage.success('密码已修改，请重新登录')
    await router.replace('/login')
  } catch {
    // 请求层会显示服务器返回的提示
  } finally {
    changing.value = false
  }
}

onMounted(loadProfile)
</script>

<style scoped>
.profile-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 17px; align-items: start; }
h2 { font-size: 16px; }
.password-note { margin-bottom: 18px; color: var(--muted); }
.retry-button { margin-top: 12px; }
@media (max-width: 780px) { .profile-grid { grid-template-columns: 1fr; } }
</style>
