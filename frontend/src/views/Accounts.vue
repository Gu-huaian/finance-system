<template>
  <div class="accounts-page">
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <div class="toolbar-title">账户总览</div>
        <el-button type="primary" :icon="Plus" @click="openDialog()">
          新增账户
        </el-button>
      </div>
      <div class="summary" v-loading="loading">
        <div class="summary-item">
          <span class="label">账户数</span>
          <span class="value">{{ summary.amount }}</span>
        </div>
        <div class="summary-item">
          <span class="label">总资产</span>
          <span class="value primary">¥{{ summary.totalBalance }}</span>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" v-loading="loading">
      <el-table :data="tableData" border stripe>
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
        <el-table-column label="币种" prop="currency" width="90" align="center" />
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
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          确 定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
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
  const total = active.reduce((sum, a) => sum + Number(a.balance || 0), 0)
  return {
    amount: active.length,
    totalBalance: total.toFixed(2),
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

function formatMoney(n) {
  return Number(n || 0).toFixed(2)
}

async function loadAccounts() {
  loading.value = true
  try {
    const list = await getAccounts()
    // ★ 临时：mock 列表接口不带 status/remark（文档如此），此处逐个补详情；
    // 后端就绪后若列表接口已带全量字段，直接改为 tableData.value = list 即可
    const details = []
    for (const item of list) {
      const detail = await getAccountDetail(item.id).catch(() => null)
      details.push(detail ? { ...item, ...detail } : item)
    }
    tableData.value = details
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
  await formRef.value.validate()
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
    `确定删除账户「${row.name}」吗？`,
    '删除确认',
    {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      try {
        await deleteAccount(row.id)
        ElMessage.success('删除成功')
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
  padding: 12px 16px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.toolbar-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.summary {
  display: flex;
  gap: 40px;
  margin-top: 12px;
}

.summary-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.summary-item .label {
  font-size: 12px;
  color: #909399;
}

.summary-item .value {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.summary-item .value.primary {
  color: #409eff;
}

.balance {
  font-weight: 600;
  color: #303133;
}
</style>