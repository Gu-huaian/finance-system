<template>
  <div class="bills-page">
    <PageHeading title="账单明细" description="记录收入、支出和转账，按条件查找和导出账单。">
      <template #actions>
        <el-button :icon="Download" :loading="exporting" @click="handleExport">导出 CSV</el-button>
        <el-button type="primary" :icon="Plus" @click="openDialog()">记一笔</el-button>
      </template>
    </PageHeading>
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <el-radio-group v-model="query.type" @change="handleQuery">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button :value="1">收入</el-radio-button>
          <el-radio-button :value="2">支出</el-radio-button>
          <el-radio-button :value="3">转账</el-radio-button>
        </el-radio-group>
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
      <el-table :data="tableData" empty-text="没有符合条件的账单">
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
              {{ amountPrefix(row) }}¥{{ formatMoney(row.amount) }}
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
      @opened="amountInput?.focus()"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
      >
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type" @change="changeBillType">
            <el-radio :value="1">收入</el-radio>
            <el-radio :value="2">支出</el-radio>
            <el-radio :value="3">转账</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="金额" prop="amount">
          <el-input ref="amountInput" v-model.trim="form.amount" inputmode="decimal" placeholder="例如 25.00">
            <template #prefix>¥</template>
          </el-input>
        </el-form-item>
        <el-form-item v-if="form.type !== 3" :label="labelOfAccount" prop="accountId">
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
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          保存账单
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Download } from '@element-plus/icons-vue'
import {
  getBills,
  addBill,
  updateBill,
  deleteBill,
  exportBills,
} from '../api/bills'
import { getAccounts, getAccountDetail } from '../api/accounts'
import { getCategories } from '../api/categories'
import PageHeading from '../components/PageHeading.vue'
import { formatMoney, localDateTime, monthRange } from '../utils/finance'

const route = useRoute()
const router = useRouter()

const typeMeta = {
  1: { text: '收入', tag: 'success' },
  2: { text: '支出', tag: 'danger' },
  3: { text: '转账', tag: 'info' },
}

const loading = ref(false)
const exporting = ref(false)
const tableData = ref([])
const total = ref(0)
const query = reactive({
  current: 1,
  size: 10,
  type: '',
  accountId: null,
  categoryId: null,
  keyword: '',
})
const selectedMonth = typeof route.query.month === 'string' && /^\d{4}-(0[1-9]|1[0-2])$/.test(route.query.month)
  ? monthRange(route.query.month)
  : null
const dateRange = ref(selectedMonth ? [selectedMonth.startTime, selectedMonth.endTime] : [])
let appliedFilters = {}
let latestRequest = 0

const accounts = ref([])
const allCategories = ref([])
const incomeCategories = computed(() =>
  allCategories.value.filter((c) => c.type === 1)
)
const expenseCategories = computed(() =>
  allCategories.value.filter((c) => c.type === 2)
)
const activeAccounts = computed(() =>
  accounts.value.filter((a) => a.status !== 0 || (form.id && [form.accountId, form.transferAccountId].includes(a.id)))
)
const categoryOptions = computed(() =>
  form.type === 1 ? incomeCategories.value : expenseCategories.value
)
const labelOfAccount = computed(() => (form.type === 1 ? '入账账户' : '支出账户'))

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const amountInput = ref()
const form = reactive({
  id: null,
  type: 2,
  accountId: null,
  transferAccountId: null,
  categoryId: null,
  amount: '',
  billTime: '',
  remark: '',
})

const rules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  amount: [
    { required: true, message: '请输入金额', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        const valid = /^\d{1,10}(?:\.\d{1,2})?$/.test(value) && Number(value) > 0
        callback(valid ? undefined : new Error('金额须大于 0，且最多保留两位小数'))
      },
      trigger: 'blur',
    },
  ],
  accountId: [{ required: true, message: '请选择账户', trigger: 'change' }],
  transferAccountId: [{ required: true, message: '请选择转入账户', trigger: 'change' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
}

function amountPrefix(row) {
  if (row.type === 1) return '+'
  if (row.type === 2) return '−'
  return ''
}

async function loadOptions() {
  const [accountList, categoryList] = await Promise.all([
    getAccounts(),
    getCategories(),
  ])
  // 兼容尚未在列表返回状态的接口。
  const details = await Promise.all(
    accountList.map((a) => a.status === undefined ? getAccountDetail(a.id).catch(() => null) : null)
  )
  accountList.forEach((a, i) => {
    if (details[i]) {
      a.status = details[i].status
    }
  })
  accounts.value = accountList
  allCategories.value = categoryList
}

function handleQuery() {
  query.current = 1
  const [startTime, endTime] = dateRange.value || []
  appliedFilters = {
    type: query.type || undefined,
    accountId: query.accountId || undefined,
    categoryId: query.categoryId || undefined,
    keyword: query.keyword.trim() || undefined,
    startTime,
    endTime,
  }
  loadBills()
}

function handleSizeChange() {
  query.current = 1
  loadBills()
}

async function loadBills() {
  const requestId = ++latestRequest
  loading.value = true
  try {
    const res = await getBills({ ...appliedFilters, current: query.current, size: query.size })
    if (requestId !== latestRequest) return
    tableData.value = res.records
    total.value = res.total
  } catch {
    // 请求层会显示网络或业务错误。
  } finally {
    if (requestId === latestRequest) loading.value = false
  }
}

function changeBillType() {
  form.transferAccountId = null
  form.categoryId = null
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      type: row.type,
      accountId: row.accountId,
      transferAccountId: row.transferAccountId,
      categoryId: row.categoryId,
      amount: String(row.amount),
      billTime: row.billTime,
      remark: row.remark,
    })
  } else {
    Object.assign(form, {
      id: null,
      type: query.type === 1 || query.type === 3 ? query.type : 2,
      accountId: accounts.value.find((a) => a.status !== 0)?.id ?? null,
      transferAccountId: null,
      categoryId: null,
      amount: '',
      billTime: localDateTime(),
      remark: '',
    })
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (submitting.value || !await formRef.value.validate().catch(() => false)) return
  if (form.type === 3 && form.accountId === form.transferAccountId) {
    ElMessage.warning('转入账户和转出账户必须不同')
    return
  }
  submitting.value = true
  try {
    const payload = {
      type: form.type,
      accountId: form.accountId,
      amount: Number(form.amount),
      billTime: form.billTime || localDateTime(),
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
        if (tableData.value.length === 1 && query.current > 1) query.current--
        loadBills()
      } catch (e) {
        // 错误提示已由拦截器统一弹出
      }
    })
    .catch(() => {})
}

async function handleExport() {
  if (loading.value || exporting.value) return
  if (!total.value) {
    ElMessage.warning('当前筛选下没有可导出的数据')
    return
  }
  exporting.value = true
  try {
    const blob = await exportBills(appliedFilters)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '账单-' + localDateTime().slice(0, 10) + '.csv'
    a.click()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
    ElMessage.success('导出成功')
  } catch {
    // 请求层会显示网络或业务错误。
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  handleQuery()
  await loadOptions().catch(() => {})
  if (route.query.new === '1') {
    openDialog()
    const query = { ...route.query }
    delete query.new
    router.replace({ query })
  }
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

.filter-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 12px;
}

.filter-bar > * { max-width: 100%; }

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.amount {
  font-weight: 600;
}

.amount.type-1 {
  color: var(--income);
}

.amount.type-2 {
  color: var(--expense);
}

.amount.type-3 {
  color: var(--primary);
}
</style>
