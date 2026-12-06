<template>
  <div class="bills-page">
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <el-radio-group v-model="query.type" @change="handleQuery">
          <el-radio-button :label="''">全部</el-radio-button>
          <el-radio-button :label="1">收入</el-radio-button>
          <el-radio-button :label="2">支出</el-radio-button>
          <el-radio-button :label="3">转账</el-radio-button>
        </el-radio-group>
        <div class="toolbar-actions">
          <el-button :icon="Download" @click="handleExport">导出</el-button>
          <el-button type="primary" :icon="Plus" @click="openDialog()">
            记一笔
          </el-button>
        </div>
      </div>
      <div class="filter-bar">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          clearable
          @change="handleQuery"
        />
        <el-select
          v-model="query.accountId"
          placeholder="按账户筛选"
          clearable
          style="width: 150px"
          @change="handleQuery"
        >
          <el-option
            v-for="a in accounts"
            :key="a.id"
            :label="a.name"
            :value="a.id"
          />
        </el-select>
        <el-select
          v-model="query.categoryId"
          placeholder="按分类筛选"
          clearable
          style="width: 150px"
          @change="handleQuery"
        >
          <el-option-group label="收入">
            <el-option
              v-for="c in incomeCategories"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-option-group>
          <el-option-group label="支出">
            <el-option
              v-for="c in expenseCategories"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-option-group>
        </el-select>
        <el-input
          v-model="query.keyword"
          placeholder="备注关键字"
          clearable
          style="width: 160px"
          @keyup.enter="handleQuery"
          @clear="handleQuery"
        />
        <el-button type="primary" plain :icon="Search" @click="handleQuery">
          查询
        </el-button>
      </div>
    </el-card>

    <el-card shadow="never" v-loading="loading">
      <el-table :data="tableData" border stripe>
        <el-table-column label="时间" prop="billTime" width="170" />
        <el-table-column label="类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="typeMeta[row.type].tag">
              {{ typeMeta[row.type].text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="120">
          <template #default="{ row }">
            <span>{{ row.type === 3 ? '转账' : row.categoryName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="账户" min-width="120">
          <template #default="{ row }">
            <template v-if="row.type === 3">
              {{ row.accountName }} → {{ row.transferAccountName }}
            </template>
            <template v-else>{{ row.accountName }}</template>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="150" align="right">
          <template #default="{ row }">
            <span :class="['amount', 'type-' + row.type]">
              {{ amountPrefix(row) }} {{ formatMoney(row.amount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip>
          <template #default="{ row }"> {{ row.remark || '-' }} </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadBills"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑账单' : '记一笔'"
      width="560px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
      >
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio :label="1">收入</el-radio>
            <el-radio :label="2">支出</el-radio>
            <el-radio :label="3">转账</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="金额" prop="amount">
          <el-input-number
            v-model="form.amount"
            :precision="2"
            :step="10"
            :min="0.01"
            :controls="false"
            style="width: 100%"
            placeholder="大于 0，最多两位小数"
          />
        </el-form-item>
        <el-form-item v-if="form.type !== 3" :label="labelOfAccount">
          <el-select v-model="form.accountId" placeholder="请选择账户" style="width: 100%">
            <el-option
              v-for="a in activeAccounts"
              :key="a.id"
              :label="a.name"
              :value="a.id"
            />
          </el-select>
        </el-form-item>
        <template v-else>
          <el-form-item label="转出账户" prop="accountId">
            <el-select v-model="form.accountId" placeholder="转出账户" style="width: 100%">
              <el-option
                v-for="a in activeAccounts"
                :key="a.id"
                :label="a.name"
                :value="a.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="转入账户" prop="transferAccountId">
            <el-select
              v-model="form.transferAccountId"
              placeholder="转入账户"
              style="width: 100%"
            >
              <el-option
                v-for="a in activeAccounts"
                :key="a.id"
                :label="a.name"
                :value="a.id"
                :disabled="a.id === form.accountId"
              />
            </el-select>
          </el-form-item>
        </template>
        <el-form-item v-if="form.type !== 3" label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option
              v-for="c in categoryOptions"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="记账时间" prop="billTime">
          <el-date-picker
            v-model="form.billTime"
            type="datetime"
            placeholder="选填，默认当前时间"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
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
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Download } from '@element-plus/icons-vue'
import {
  getBills,
  addBill,
  updateBill,
  deleteBill,
} from '../api/bills'
import { getAccounts } from '../api/accounts'
import { getCategories } from '../api/categories'

const typeMeta = {
  1: { text: '收入', tag: 'success' },
  2: { text: '支出', tag: 'danger' },
  3: { text: '转账', tag: 'info' },
}

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const query = reactive({
  current: 1,
  size: 10,
  type: '',
  accountId: null,
  categoryId: null,
  startTime: '',
  endTime: '',
  keyword: '',
})
const dateRange = ref([])

const accounts = ref([])
const allCategories = ref([])
const incomeCategories = computed(() =>
  allCategories.value.filter((c) => c.type === 1)
)
const expenseCategories = computed(() =>
  allCategories.value.filter((c) => c.type === 2)
)
const activeAccounts = computed(() =>
  accounts.value.filter((a) => a.status === 1 || a.status === undefined)
)
const categoryOptions = computed(() =>
  form.type === 1 ? incomeCategories.value : expenseCategories.value
)
const labelOfAccount = computed(() => (form.type === 1 ? '入账账户' : '支出账户'))

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  type: 2,
  accountId: null,
  transferAccountId: null,
  categoryId: null,
  amount: null,
  billTime: '',
  remark: '',
})

const rules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
  accountId: [{ required: true, message: '请选择账户', trigger: 'change' }],
  transferAccountId: [{ required: true, message: '请选择转入账户', trigger: 'change' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
}

function formatMoney(n) {
  return Number(n || 0).toFixed(2)
}

function amountPrefix(row) {
  if (row.type === 1) return '+'
  return '-'
}

async function loadOptions() {
  const [accountList, categoryList] = await Promise.all([
    getAccounts(),
    getCategories(),
  ])
  // 账户列表接口不带 status，补一次详情（与账户页一致的做法）
  const details = await Promise.all(
    accountList.map((a) =>
      accountsStatusStore[a.id]
        ? Promise.resolve(accountsStatusStore[a.id])
        : import('../api/accounts').then((m) =>
            m.getAccountDetail(a.id).catch(() => null)
          )
    )
  )
  accountList.forEach((a, i) => {
    if (details[i]) {
      a.status = details[i].status
      accountsStatusStore[a.id] = details[i]
    }
  })
  accounts.value = accountList
  allCategories.value = categoryList
}

// options 里的账户状态缓存（避免每次打开都请求详情）
const accountsStatusStore = {}

async function handleQuery() {
  query.current = 1
  loadBills()
}

function handleSizeChange() {
  query.current = 1
  loadBills()
}

async function loadBills() {
  loading.value = true
  try {
    const params = { current: query.current, size: query.size }
    if (query.type) params.type = query.type
    if (query.accountId) params.accountId = query.accountId
    if (query.categoryId) params.categoryId = query.categoryId
    if (dateRange.value && dateRange.value.length === 2) {
      params.startTime = dateRange.value[0]
      params.endTime = dateRange.value[1]
    }
    if (query.keyword) params.keyword = query.keyword
    const res = await getBills(params)
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

watch(
  () => form.type,
  () => {
    form.accountId = null
    form.transferAccountId = null
    form.categoryId = null
  }
)

async function openDialog(row) {
  await loadOptions()
  if (row) {
    Object.assign(form, {
      id: row.id,
      type: row.type,
      accountId: row.accountId,
      transferAccountId: row.transferAccountId,
      categoryId: row.categoryId,
      amount: row.amount,
      billTime: row.billTime,
      remark: row.remark,
    })
  } else {
    Object.assign(form, {
      id: null,
      type: query.type === 1 || query.type === 3 ? query.type : 2,
      accountId: null,
      transferAccountId: null,
      categoryId: null,
      amount: null,
      billTime: '',
      remark: '',
    })
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    const payload = {
      type: form.type,
      accountId: form.accountId,
      amount: form.amount,
      billTime: form.billTime,
      remark: form.remark,
    }
    if (form.type === 3) {
      payload.transferAccountId = form.transferAccountId
    } else {
      payload.categoryId = form.categoryId
    }
    if (form.id) {
      await updateBill(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await addBill(payload)
      ElMessage.success('记账成功')
    }
    dialogVisible.value = false
    loadBills()
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    submitting.value = false
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(
    `确定删除这条记录吗？删除后账户余额将自动冲正。`,
    '删除确认',
    {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      try {
        await deleteBill(row.id)
        ElMessage.success('删除成功')
        loadBills()
      } catch (e) {
        // 错误提示已由拦截器统一弹出
      }
    })
    .catch(() => {})
}

// ★ 临时：mock 环境本地导出 CSV（后端就绪后删除本函数，
// 改为调用 api/bills.js 中已封装好的 exportBills(params, responseType='blob') 做 Blob 下载）
function handleExport() {
  if (!tableData.value.length) {
    ElMessage.warning('当前筛选下没有可导出的数据')
    return
  }
  if (import.meta.env.DEV) {
    const header = ['时间', '类型', '分类', '账户', '金额', '备注']
    const lines = tableData.value.map((r) =>
      [
        r.billTime,
        typeMeta[r.type].text,
        r.type === 3 ? '转账' : r.categoryName || '',
        r.type === 3
          ? `${r.accountName}->${r.transferAccountName}`
          : r.accountName,
        (r.type === 1 ? '+' : '-') + Number(r.amount).toFixed(2),
        r.remark || '',
      ]
        .map((v) => String(v).replace(/,/g, '，'))
        .join(',')
    )
    const csv = '\uFEFF' + [header.join(','), ...lines].join('\n')
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `bills_${Date.now()}.csv`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
    return
  }
  ElMessage.info('后端导出接口就绪后启用真实导出')
}
// ★ 临时 mock 结束

onMounted(async () => {
  await loadOptions()
  loadBills()
})
</script>

<style scoped>
.bills-page {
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

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.filter-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 12px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.amount {
  font-weight: 600;
}

.amount.type-1 {
  color: #67c23a;
}

.amount.type-2 {
  color: #f56c6c;
}

.amount.type-3 {
  color: #909399;
}
</style>