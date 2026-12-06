<template>
  <div class="dashboard-page">
    <!-- 欢迎语 -->
    <div class="welcome">
      <div class="welcome-title">
        你好，{{ userStore.name }}，欢迎回来
      </div>
      <div class="welcome-sub">{{ today }} · 保持记账，掌控财务</div>
    </div>

    <el-row :gutter="16">
      <!-- 本月收支总览 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" v-loading="summaryLoading">
          <template #header>
            <div class="card-header">
              <span>本月收支（{{ summary.month }}）</span>
              <el-date-picker
                v-model="month"
                type="month"
                placeholder="选择月份"
                size="small"
                value-format="YYYY-MM"
                :clearable="false"
                @change="loadSummary"
              />
            </div>
          </template>
          <div class="summary-cards">
            <div class="s-card income">
              <span class="s-label">收入</span>
              <span class="s-value">¥ {{ formatMoney(summary.income) }}</span>
            </div>
            <div class="s-card expense">
              <span class="s-label">支出</span>
              <span class="s-value">¥ {{ formatMoney(summary.expense) }}</span>
            </div>
            <div class="s-card balance">
              <span class="s-label">结余</span>
              <span class="s-value">¥ {{ formatMoney(summary.balance) }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 总资产概览 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" v-loading="accountLoading">
          <template #header>
            <span>账户总资产</span>
          </template>
          <div class="asset-total">¥ {{ formatMoney(totalAsset) }}</div>
          <el-table :data="accountTop" border stripe size="small">
            <el-table-column label="账户" prop="name" min-width="100" />
            <el-table-column label="类型" width="90" align="center">
              <template #default="{ row }">{{ accountTypeText(row.type) }}</template>
            </el-table-column>
            <el-table-column label="余额" width="130" align="right">
              <template #default="{ row }">
                ¥ {{ formatMoney(row.balance) }}
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <!-- 最近收支趋势 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" v-loading="trendLoading">
          <template #header>
            <span>最近 6 个月收支趋势</span>
          </template>
          <div ref="trendRef" class="chart" />
        </el-card>
      </el-col>

      <!-- 最近账单 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" v-loading="billLoading">
          <template #header>
            <div class="card-header">
              <span>最近账单</span>
              <router-link class="more-link" to="/bills">查看全部 →</router-link>
            </div>
          </template>
          <el-table :data="recentBills" border stripe size="small">
            <el-table-column label="日期" width="100" prop="billTime" />
            <el-table-column label="分类" width="90" prop="categoryName">
              <template #default="{ row }">{{ row.categoryName || '转账' }}</template>
            </el-table-column>
            <el-table-column label="账户" min-width="90" prop="accountName" />
            <el-table-column label="金额" width="130" align="right">
              <template #default="{ row }">
                <span :class="row.type === 1 ? 'income-text' : row.type === 2 ? 'expense-text' : ''">
                  {{ typeSign(row.type) }} ¥ {{ formatMoney(row.amount) }}
                </span>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!billLoading && !recentBills.length" description="还没有记账记录" :image-size="50" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'
import { getStatisticsSummary, getStatisticsTrend } from '../api/statistics'
import { getAccounts } from '../api/accounts'
import { getBills } from '../api/bills'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
})

const month = ref(getDefaultMonth())
const summary = ref({ income: 0, expense: 0, balance: 0, month: '' })
const summaryLoading = ref(false)

const accounts = ref([])
const accountLoading = ref(false)

const trendData = ref(null)
const trendLoading = ref(false)
const trendRef = ref()
let trendChart = null

const bills = ref([])
const billLoading = ref(false)

function getDefaultMonth() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

function formatMoney(n) {
  return Number(n || 0).toFixed(2)
}

function typeSign(type) {
  if (type === 1) return '+'
  if (type === 2) return '-'
  return ''
}

function accountTypeText(type) {
  const map = {
    1: '现金',
    2: '银行卡',
    3: '支付宝',
    4: '微信',
    5: '其他',
  }
  return map[type] || '其他'
}

const totalAsset = computed(() =>
  accounts.value.reduce((s, a) => s + Number(a.balance || 0), 0)
)
const accountTop = computed(() => [...accounts.value].sort((a, b) => b.balance - a.balance).slice(0, 4))

const recentBills = computed(() =>
  [...bills.value].sort((a, b) => (b.billTime || '').localeCompare(a.billTime || '')).slice(0, 5)
)

async function loadSummary() {
  summaryLoading.value = true
  try {
    summary.value = await getStatisticsSummary({ month: month.value })
  } finally {
    summaryLoading.value = false
  }
}

async function loadAccounts() {
  accountLoading.value = true
  try {
    accounts.value = await getAccounts()
  } finally {
    accountLoading.value = false
  }
}

async function loadTrend() {
  trendLoading.value = true
  try {
    const res = await getStatisticsTrend({ months: 6 })
    trendData.value = res
    if (trendChart) {
      trendChart.dispose()
    }
    trendChart = echarts.init(trendRef.value)
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['收入', '支出'], top: 0 },
      grid: { left: 50, right: 20, top: 36, bottom: 30 },
      xAxis: { type: 'category', data: res.months, axisLabel: { interval: 0 } },
      yAxis: { type: 'value' },
      series: [
        {
          name: '收入',
          type: 'line',
          smooth: true,
          data: res.income,
          areaStyle: { opacity: 0.15 },
          itemStyle: { color: '#67C23A' },
        },
        {
          name: '支出',
          type: 'line',
          smooth: true,
          data: res.expense,
          areaStyle: { opacity: 0.15 },
          itemStyle: { color: '#F56C6C' },
        },
      ],
    })
  } finally {
    trendLoading.value = false
  }
}

async function loadBills() {
  billLoading.value = true
  try {
    const res = await getBills({ current: 1, size: 5 })
    bills.value = res.records || []
  } finally {
    billLoading.value = false
  }
}

function handleResize() {
  trendChart?.resize()
}

onMounted(() => {
  loadSummary()
  loadAccounts()
  loadTrend()
  loadBills()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  trendChart = null
})
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome {
  padding: 4px 0;
}

.welcome-title {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
}

.welcome-sub {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.summary-cards {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.s-card {
  flex: 1;
  min-width: 130px;
  border-radius: 8px;
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: #fff;
}

.s-card.income {
  background: linear-gradient(135deg, #67c23a, #54a72e);
}

.s-card.expense {
  background: linear-gradient(135deg, #f56c6c, #e05555);
}

.s-card.balance {
  background: linear-gradient(135deg, #409eff, #2f7fe0);
}

.s-label {
  font-size: 12px;
  opacity: 0.85;
}

.s-value {
  font-size: 20px;
  font-weight: 700;
}

.asset-total {
  font-size: 30px;
  font-weight: 700;
  color: #409eff;
  margin-bottom: 12px;
}

.chart {
  height: 320px;
}

.more-link {
  font-size: 13px;
  text-decoration: none;
}

.income-text {
  color: #67c23a;
  font-weight: 600;
}

.expense-text {
  color: #f56c6c;
  font-weight: 600;
}
</style>