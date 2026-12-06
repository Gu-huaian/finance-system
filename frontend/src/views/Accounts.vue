<template>
  <div class="accounts-page">
    <PageHeading title="账户管理" description="查看各资金账户的余额，管理日常记账账户。">
      <template #actions><el-button type="primary" :icon="Plus" @click="openDialog()">新增账户</el-button></template>
    </PageHeading>
    <el-card shadow="never" class="toolbar-card">
      <div class="summary" v-loading="loading">
        <div class="summary-item">
          <span class="label">启用账户</span>
          <span class="value">{{ summary.amount }}</span>
        </div>
        <div class="summary-item">
          <span class="label">总资产</span>
          <span class="value primary">¥{{ summary.totalBalance }}</span>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" v-loading="loading">
      <template #header>资金账户</template>
      <el-table :data="tableData" empty-text="暂无资金账户">
        <el-table-column label="账户名" prop="name" min-width="130" />
        <el-table-column label="类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="typeColor[row.type] || 'info'">
              {{ typeMap[row.type] || '其他' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="余额" width="160" align="right">
          <template #default="{ row }">
            <span class="balance">{{ formatMoney(row.balance) }} {{ row.currency }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button
              link
              type="danger"
              :disabled="row.status === 0"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑账户' : '新增账户'"
      width="500px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
      >
        <el-form-item label="账户名称" prop="name">
          <el-input
            v-model="form.name"
            placeholder="1-20 字符"
            maxlength="20"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="账户类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择账户类型" style="width: 100%">
            <el-option
              v-for="(label, key) in typeMap"
              :key="key"
              :label="label"
              :value="Number(key)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="初始余额" prop="initialBalance" v-if="!form.id">
          <el-input-number
            v-model="form.initialBalance"
            :precision="2"
            :step="100"
            :min="0"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="币种" prop="currency">
          <el-input v-model="form.currency" placeholder="CNY" maxlength="10" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="2"
            maxlength="255"
            placeholder="选填，最大 255 字符"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          保存账户
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import PageHeading from '../components/PageHeading.vue'
import { formatMoney } from '../utils/finance'
import {
  getAccounts,
  getAccountDetail,
  addAccount,
  updateAccount,
  deleteAccount,
} from '../api/accounts'

const typeMap = { 1: '现金', 2: '银行卡', 3: '支付宝', 4: '微信', 5: '其他' }
const typeColor = { 1: '', 2: 'primary', 3: 'warning', 4: 'success', 5: 'info' }

const loading = ref(false)
const tableData = ref([])
const summary = computed(() => {
  const active = tableData.value.filter((a) => a.status === 1)
  const total = tableData.value.reduce((sum, a) => sum + Number(a.balance || 0), 0)
  return {
    amount: active.length,
    totalBalance: formatMoney(total),
  }
})

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  name: '',
  type: 1,
  initialBalance: 0,
  currency: 'CNY',
  remark: '',
})

const rules = {
  name: [
    { required: true, message: '请输入账户名称', trigger: 'blur' },
    { min: 1, max: 20, message: '长度 1-20 个字符', trigger: 'blur' },
  ],
  type: [{ required: true, message: '请选择账户类型', trigger: 'change' }],
  currency: [
    { required: true, message: '请输入币种', trigger: 'blur' },
    { max: 10, message: '币种最多 10 字符', trigger: 'blur' },
  ],
}

async function loadAccounts() {
  loading.value = true
  try {
    const list = await getAccounts()
    tableData.value = await Promise.all(list.map(async (item) => {
      if (item.status !== undefined) return item
      const detail = await getAccountDetail(item.id).catch(() => null)
      return { ...item, ...detail }
    }))
  } catch {
    // 请求层会显示网络或业务错误。
  } finally {
    loading.value = false
  }
}

async function openDialog(row) {
  if (row) {
    const detail =
      (await getAccountDetail(row.id).catch(() => null)) || row
    Object.assign(form, {
      id: detail.id,
      name: detail.name,
      type: detail.type,
      initialBalance: detail.initialBalance ?? 0,
      currency: detail.currency || 'CNY',
      remark: detail.remark || '',
    })
  } else {
    Object.assign(form, {
      id: null,
      name: '',
      type: 1,
      initialBalance: 0,
      currency: 'CNY',
      remark: '',
    })
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (submitting.value || !await formRef.value.validate().catch(() => false)) return
  submitting.value = true
  try {
    if (form.id) {
      await updateAccount(form.id, {
        name: form.name,
        type: form.type,
        remark: form.remark,
      })
      ElMessage.success('修改成功')
    } else {
      await addAccount({
        name: form.name,
        type: form.type,
        initialBalance: form.initialBalance,
        currency: form.currency,
        remark: form.remark,
      })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadAccounts()
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    submitting.value = false
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(
    `确定移除账户「${row.name}」吗？有余额或关联账单的账户将被停用。`,
    '删除确认',
    {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      try {
        const result = await deleteAccount(row.id)
        ElMessage.success(result?.status === 0 ? '账户已停用' : '账户操作成功')
        loadAccounts()
      } catch (e) {
        // 文档规定：余额不为 0 或存在账单时改为停用，拦截器已弹出后端/模拟提示
      }
    })
    .catch(() => {})
}

onMounted(loadAccounts)
</script>

<style scoped>
.accounts-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toolbar-card :deep(.el-card__body) {
  padding: 20px;
  background: linear-gradient(115deg, var(--accent-soft), var(--surface) 75%);
}

.summary {
  display: flex;
  flex-wrap: wrap;
  gap: 19px 45px;
}

.summary-item {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.summary-item .label {
  font-size: 12px;
  color: var(--muted);
}

.summary-item .value {
  font-size: 26px;
  font-weight: 690;
}

.summary-item .value.primary {
  color: var(--primary);
}

.balance {
  font-weight: 600;
  color: var(--ink);
}
</style>
