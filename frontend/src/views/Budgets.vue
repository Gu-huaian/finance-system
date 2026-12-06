<template>
  <div class="budgets-page">
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <el-date-picker
          v-model="month"
          type="month"
          placeholder="选择月份"
          value-format="YYYY-MM"
          @change="handleMonthChange"
        />
        <div class="toolbar-actions">
          <el-button type="primary" :icon="Plus" @click="openDialog()">
            新增预算
          </el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" v-loading="loading">
      <!-- 总预算概览 -->
      <div v-if="totalBudget" class="total-budget">
        <div class="total-head">
          <span class="total-title">总预算</span>
          <span class="total-amount">
            ¥ {{ formatMoney(totalBudget.amount) }}
          </span>
        </div>
        <el-progress
          :percentage="Math.min(totalBudget.progress, 100)"
          :stroke-width="16"
          :status="progressStatus(totalBudget)"
          text-inside
        />
        <div class="total-foot">
          <span>已用 ¥ {{ formatMoney(totalBudget.used) }}</span>
          <span>剩余 ¥ {{ formatMoney(totalBudget.amount - totalBudget.used) }}</span>
          <span
            v-if="totalBudget.isOverBudget"
            class="warn-text"
          >已超支</span>
          <span v-else-if="totalBudget.warned" class="warn-text">已超提醒阈值</span>
        </div>
      </div>

      <el-divider v-if="totalBudget && categoryBudgets.length" />

      <!-- 分类预算列表 -->
      <el-table
        v-if="categoryBudgets.length"
        :data="categoryBudgets"
        border
        stripe
      >
        <el-table-column label="分类" min-width="120">
          <template #default="{ row }">
            <span>{{ categoryName(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="预算金额" width="130" align="right">
          <template #default="{ row }">
            ¥ {{ formatMoney(row.amount) }}
          </template>
        </el-table-column>
        <el-table-column label="已用" width="130" align="right">
          <template #default="{ row }">
            <span :class="{ 'over-text': row.isOverBudget }">
              ¥ {{ formatMoney(row.used) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="进度" min-width="200">
          <template #default="{ row }">
            <el-progress
              :percentage="Math.min(row.progress, 100)"
              :status="progressStatus(row)"
            />
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isOverBudget" type="danger">已超支</el-tag>
            <el-tag v-else-if="row.warned" type="warning">预警中</el-tag>
            <el-tag v-else type="success">正常</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!loading && !totalBudget && !categoryBudgets.length"
        description="本月还没有设置预算，点击右上角新增"
      />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑预算' : '新增预算'"
      width="520px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
      >
        <el-form-item label="生效月份" prop="month">
          <el-date-picker
            v-model="form.month"
            type="month"
            placeholder="选择月份"
            value-format="YYYY-MM"
            style="width: 100%"
            :disabled="!!form.id"
          />
        </el-form-item>
        <el-form-item label="预算类型" prop="budgetType">
          <el-radio-group v-model="form.budgetType" :disabled="!!form.id">
            <el-radio :label="1">总预算</el-radio>
            <el-radio :label="2">分类预算</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.budgetType === 2" label="关联分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择支出分类" style="width: 100%">
            <el-option
              v-for="c in expenseCategories"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="预算金额" prop="amount">
          <el-input-number
            v-model="form.amount"
            :precision="2"
            :step="100"
            :min="0.01"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="提醒阈值" prop="warnThreshold">
          <el-slider
            v-model="form.warnThreshold"
            :min="1"
            :max="100"
            show-input
          />
          <div class="threshold-hint">达到该百分比时提醒（默认 80%）</div>
        </el-form-item>
        <el-form-item v-if="form.id" label="启用状态" prop="status">
          <el-switch
            v-model="form.status"
            :active-value="1"
            :inactive-value="0"
            active-text="启用"
            inactive-text="停用"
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
  getBudgets,
  getBudgetDetail,
  addBudget,
  updateBudget,
  deleteBudget,
  getBudgetProgress,
} from '../api/budgets'
import { getCategories } from '../api/categories'

const loading = ref(false)
const month = ref(getDefaultMonth())
const budgets = ref([])
const progressList = ref([])
const allCategories = ref([])

const expenseCategories = computed(() =>
  allCategories.value.filter((c) => c.type === 2)
)

const totalBudget = computed(() =>
  progressList.value.find((p) => p.budgetType === 1) || null
)
const categoryBudgets = computed(() =>
  budgets.value
    .filter((b) => b.budgetType === 2)
    .map((b) => {
      const p = progressList.value.find((x) => x.budgetId === b.id)
      return p
        ? { ...b, used: p.used, progress: p.progress, isOverBudget: p.isOverBudget, warned: p.warned }
        : { ...b, used: 0, progress: 0, isOverBudget: false, warned: false }
    })
)

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  month: '',
  budgetType: 1,
  categoryId: null,
  amount: null,
  warnThreshold: 80,
  status: 1,
})

const rules = {
  month: [{ required: true, message: '请选择月份', trigger: 'change' }],
  budgetType: [{ required: true, message: '请选择预算类型', trigger: 'change' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  amount: [{ required: true, message: '请输入预算金额', trigger: 'blur' }],
}

function getDefaultMonth() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

function formatMoney(n) {
  return Number(n || 0).toFixed(2)
}

function progressStatus(row) {
  if (row.isOverBudget) return 'exception'
  if (row.warned) return 'warning'
  return undefined
}

function categoryName(row) {
  if (row.categoryId == null) return '全部支出'
  const c = allCategories.value.find((x) => x.id === row.categoryId)
  return c ? c.name : `分类${row.categoryId}`
}

async function loadData() {
  loading.value = true
  try {
    const [budgetList, progress, categoryList] = await Promise.all([
      getBudgets({ month: month.value }),
      getBudgetProgress({ month: month.value }),
      getCategories(),
    ])
    budgets.value = budgetList
    progressList.value = progress
    allCategories.value = categoryList
  } finally {
    loading.value = false
  }
}

function handleMonthChange() {
  loadData()
}

async function openDialog(row) {
  await loadCategories()
  if (row) {
    const detail =
      (await getBudgetDetail(row.budgetId || row.id).catch(() => null)) || row
    Object.assign(form, {
      id: detail.id,
      month: detail.month,
      budgetType: detail.budgetType,
      categoryId: detail.categoryId,
      amount: detail.amount,
      warnThreshold: detail.warnThreshold ?? 80,
      status: detail.status ?? 1,
    })
  } else {
    Object.assign(form, {
      id: null,
      month: month.value,
      budgetType: 1,
      categoryId: null,
      amount: null,
      warnThreshold: 80,
      status: 1,
    })
  }
  dialogVisible.value = true
}

async function loadCategories() {
  if (allCategories.value.length) return
  allCategories.value = await getCategories()
}

async function handleSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    const payload = {
      budgetType: form.budgetType,
      categoryId: form.budgetType === 2 ? form.categoryId : null,
      amount: form.amount,
      month: form.month,
      warnThreshold: form.warnThreshold,
    }
    if (form.id) {
      await updateBudget(form.id, {
        amount: form.amount,
        warnThreshold: form.warnThreshold,
        status: form.status,
      })
      ElMessage.success('修改成功')
    } else {
      await addBudget(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    submitting.value = false
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(
    `确定删除「${categoryName(row)}」预算吗？`,
    '删除确认',
    {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      try {
        await deleteBudget(row.budgetId || row.id)
        ElMessage.success('删除成功')
        loadData()
      } catch (e) {
        // 错误提示已由拦截器统一弹出
      }
    })
    .catch(() => {})
}

onMounted(loadData)
</script>

<style scoped>
.budgets-page {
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

.total-budget {
  max-width: 720px;
}

.total-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 12px;
}

.total-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.total-amount {
  font-size: 22px;
  font-weight: 700;
  color: #409eff;
}

.total-foot {
  display: flex;
  gap: 24px;
  margin-top: 8px;
  font-size: 13px;
  color: #909399;
}

.warn-text,
.over-text {
  color: #f56c6c;
  font-weight: 600;
}

.threshold-hint {
  font-size: 12px;
  color: #909399;
  line-height: 1.4;
}
</style>