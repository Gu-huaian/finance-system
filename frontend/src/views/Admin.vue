<template>
  <div>
    <PageHeading title="系统管理" description="查看运行数据、管理账号状态并维护系统预设分类。" />
    <section class="admin-totals" aria-label="系统运行数据" v-loading="overviewLoading">
      <article v-for="item in metrics" :key="item.key" class="panel">
        <span>{{ item.label }}</span><strong>{{ overview?.[item.key] ?? '—' }}</strong>
      </article>
    </section>

    <el-tabs v-model="tab">
      <el-tab-pane label="用户管理" name="users">
        <el-card shadow="never" v-loading="usersLoading">
          <el-table :data="users" empty-text="暂无用户">
            <el-table-column prop="username" label="用户名" min-width="120" />
            <el-table-column prop="nickname" label="昵称" min-width="110" />
            <el-table-column label="角色" width="95">
              <template #default="{ row }">{{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="95">
              <template #default="{ row }"><el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="createTime" label="注册时间" min-width="165" />
            <el-table-column label="操作" width="110" align="right">
              <template #default="{ row }">
                <el-button v-if="row.role !== 'ADMIN'" link :type="row.enabled ? 'danger' : 'primary'" :loading="savingId === row.id" :disabled="savingId !== null" @click="toggleUser(row)">
                  {{ row.enabled ? '停用' : '启用' }}
                </el-button>
                <span v-else>—</span>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination v-if="total > size" v-model:current-page="current" :page-size="size" :total="total" layout="total, prev, pager, next" @current-change="loadUsers" />
        </el-card>
      </el-tab-pane>
      <el-tab-pane label="系统预设分类" name="presets" lazy>
        <Categories presets @changed="loadOverview" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '../components/PageHeading.vue'
import Categories from './Categories.vue'
import request from '../utils/request'

const metrics = [
  { label: '注册用户', key: 'users' },
  { label: '启用用户', key: 'enabledUsers' },
  { label: '有效账单', key: 'bills' },
  { label: '预设分类', key: 'presets' },
]
const tab = ref('users')
const overview = ref(null)
const users = ref([])
const total = ref(0)
const current = ref(1)
const size = 10
const savingId = ref(null)
const overviewLoading = ref(false)
const usersLoading = ref(false)

async function loadOverview() {
  overviewLoading.value = true
  try {
    overview.value = await request.get('/admin/overview')
  } catch {
    overview.value = null
  } finally {
    overviewLoading.value = false
  }
}

async function loadUsers() {
  usersLoading.value = true
  try {
    const result = await request.get('/admin/users', { params: { current: current.value, size } })
    users.value = result.records
    total.value = result.total
  } catch {
    // 请求层会显示网络或业务错误。
  } finally {
    usersLoading.value = false
  }
}

async function toggleUser(row) {
  const label = row.enabled ? '停用' : '启用'
  const confirmed = await ElMessageBox.confirm('确定' + label + '账号「' + row.username + '」吗？', label + '账号', {
    confirmButtonText: label,
    cancelButtonText: '取消',
  }).catch(() => false)
  if (!confirmed || savingId.value !== null) return
  savingId.value = row.id
  try {
    await request.put('/admin/users/' + row.id, { enabled: !row.enabled })
    ElMessage.success('账号已' + label)
    await Promise.all([loadOverview(), loadUsers()])
  } catch {
    // 请求层会显示网络或业务错误。
  } finally {
    savingId.value = null
  }
}

onMounted(() => {
  loadOverview()
  loadUsers()
})
</script>

<style scoped>
.admin-totals { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 17px; margin-bottom: 20px; }
.admin-totals article { display: grid; padding: 17px 20px; gap: 10px; }
.admin-totals span { color: var(--muted); }
.admin-totals strong { color: var(--primary); font-size: 27px; }
.el-pagination { margin-top: 15px; justify-content: flex-end; }
@media (max-width: 680px) { .admin-totals { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 9px; } }
</style>
