<template>
  <div class="dashboard">
    <PageHeading title="财务总览" :description="userStore.nickname + '，来看看你的收支和预算。'">
      <template #actions>
        <el-date-picker
          v-model="month"
          type="month"
          format="YYYY 年 M 月"
          value-format="YYYY-MM"
          aria-label="统计月份"
          :clearable="false"
          size="large"
          style="width: 150px"
          @change="loadMonth"
        />
        <el-button type="primary" size="large" :icon="Plus" @click="router.push('/bills?new=1')">记一笔</el-button>
      </template>
    </PageHeading>

    <div v-if="error" class="dashboard-error">
      <el-alert title="部分财务数据暂时无法加载" type="error" :closable="false" show-icon />
      <el-button @click="loadAll">重试</el-button>
    </div>

    <section class="metrics" aria-label="财务指标">
      <article class="asset-card" v-loading="assetLoading">
        <div class="asset-orbit" aria-hidden="true"><i></i><i></i><i></i></div>
        <div class="asset-label"><el-icon><Wallet /></el-icon> 账户总资产</div>
        <strong class="asset-amount"><small>¥</small> {{ assetValue === null ? '—' : formatMoney(assetValue) }}</strong>
        <RouterLink to="/accounts" class="asset-link">查看账户 <el-icon><ArrowRight /></el-icon></RouterLink>
      </article>
      <article v-for="metric in metrics" :key="metric.key" class="panel metric" v-loading="monthLoading">
        <span class="metric-icon" :data-tone="metric.tone"><el-icon><component :is="metric.icon" /></el-icon></span>
        <span class="metric-label">{{ month === currentMonth ? '本月' : '当月' }}{{ metric.label }}</span>
        <strong><small>¥</small> {{ summary ? formatMoney(summary[metric.key]) : '—' }}</strong>
      </article>
    </section>

    <div class="dashboard-grid">
      <section class="panel chart-panel" v-loading="trendLoading">
        <div class="panel-heading">
          <div><h2>收支趋势</h2><p>按月对比收入与支出</p></div>
          <div class="chart-actions">
            <ChartModePicker v-model="trendMode" label="收支趋势图表样式" :choices="trendModes" />
            <el-select v-model="trendMonths" size="small" aria-label="趋势月份数" style="width: 104px" @change="loadTrend">
              <el-option v-for="count in [3, 6, 12]" :key="count" :value="count" :label="'近 ' + count + ' 个月'" />
            </el-select>
          </div>
        </div>
        <div class="chart-key"><span class="income-key">收入</span><span class="expense-key">支出</span></div>
        <div class="trend-plot"><FinanceChart :option="trendChart" label="月度收支趋势" empty-text="所选范围内暂无收支记录" /></div>
      </section>

      <section class="panel chart-panel" v-loading="monthLoading">
        <div class="panel-heading">
          <div><h2>支出构成</h2><p>{{ monthLabel }}各分类支出</p></div>
          <div class="chart-actions">
            <ChartModePicker v-model="categoryMode" label="支出构成图表样式" :choices="categoryModes" />
            <RouterLink :to="{ path: '/statistics', query: { month } }" class="text-link" aria-label="查看详细统计" title="查看详细统计"><el-icon><ArrowRight /></el-icon></RouterLink>
          </div>
        </div>
        <div class="category-content" :class="{ 'category-ranked': categoryMode === 'bar' }">
          <div class="donut-plot">
            <FinanceChart :option="categoryChart" label="支出分类占比图" empty-text="本月暂无支出" />
            <div v-if="categoryChart && categoryMode === 'donut'" class="donut-total"><span>总支出</span><strong>¥{{ formatMoney(summary?.expense) }}</strong></div>
          </div>
          <ul v-if="categories.length && categoryMode !== 'bar'" class="category-key" aria-label="分类占比">
            <li v-for="(item, index) in categories" :key="item.categoryId">
              <i :style="{ background: categoryColors[index % categoryColors.length] }"></i>
              <span>{{ item.categoryName }}</span><strong>{{ Math.round(item.percent * 100) }}%</strong>
            </li>
          </ul>
        </div>
        <p v-if="categoryMode === 'bar' && categories.length > categoryRankLimit" class="rank-note">
          显示支出最高的 {{ categoryRankLimit }} 个分类
        </p>
      </section>

      <section class="panel lower-panel" v-loading="monthLoading">
        <div class="panel-heading">
          <div><h2>最近账单</h2><p>{{ monthLabel }}最新的账单记录</p></div>
          <RouterLink :to="{ path: '/bills', query: { month } }" class="text-link">查看全部 <el-icon><ArrowRight /></el-icon></RouterLink>
        </div>
        <ul v-if="bills.length" class="recent-list">
          <li v-for="bill in bills" :key="bill.id">
            <span class="bill-icon" :data-tone="typeTone[bill.type]"><el-icon><component :is="billIcon(bill)" /></el-icon></span>
            <div class="bill-title">
              <strong>{{ bill.remark || bill.categoryName || '账户转账' }}</strong>
              <span>{{ bill.categoryName || '转账' }} · {{ bill.accountName }}</span>
            </div>
            <time :datetime="bill.billTime.replace(' ', 'T')">{{ bill.billTime.slice(5, 10).replace('-', '/') }}</time>
            <strong class="bill-amount" :data-tone="typeTone[bill.type]">{{ signs[bill.type] }}¥{{ formatMoney(bill.amount) }}</strong>
          </li>
        </ul>
        <div v-else class="section-empty">
          <span>本月暂无账单</span>
          <RouterLink to="/bills?new=1" class="text-link">新增账单 <el-icon><ArrowRight /></el-icon></RouterLink>
        </div>
      </section>

      <section class="panel lower-panel" v-loading="monthLoading">
        <div class="panel-heading">
          <div><h2>预算进度</h2><p>{{ monthLabel }}支出预算</p></div>
          <RouterLink :to="{ path: '/budgets', query: { month } }" class="text-link">管理预算 <el-icon><ArrowRight /></el-icon></RouterLink>
        </div>
        <div v-if="budget" class="budget-content">
          <div class="budget-title"><strong>月度总预算</strong><span :class="budgetTone">{{ budgetStatus }}</span></div>
          <div class="budget-amount"><strong>¥{{ formatMoney(budget.used) }}</strong><span> / ¥{{ formatMoney(budget.amount) }}</span></div>
          <el-progress :percentage="Math.min(Number(budget.progress), 100)" :show-text="false" class="budget-progress" :class="budgetTone" :stroke-width="8" aria-label="月度总预算使用进度" />
          <p><span>{{ budget.isOverBudget ? '超支 ' : '剩余 ' }}¥{{ formatMoney(Math.abs(budget.amount - budget.used)) }}</span><strong>{{ Number(budget.progress) }}%</strong></p>
        </div>
        <div v-else class="section-empty">
          <span>本月尚未设置总预算</span>
          <RouterLink :to="{ path: '/budgets', query: { month } }" class="text-link">查看预算 <el-icon><ArrowRight /></el-icon></RouterLink>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowDown, ArrowRight, ArrowUp, Briefcase, Coffee, Plus, ShoppingBag, Sort, Ticket, Van, Wallet } from '@element-plus/icons-vue'
import FinanceChart from '../components/FinanceChart.vue'
import ChartModePicker from '../components/ChartModePicker.vue'
import PageHeading from '../components/PageHeading.vue'
import { getAccounts } from '../api/accounts'
import { getBills } from '../api/bills'
import { getBudgetProgress } from '../api/budgets'
import { getStatisticsSummary, getStatisticsTrend } from '../api/statistics'
import { useUserStore } from '../stores/user'
import { categoryModes, categoryOption, categoryRankLimit, chartPalette, trendModes, trendOption } from '../utils/charts'
import { formatMoney, localMonth, monthRange } from '../utils/finance'

const router = useRouter()
const userStore = useUserStore()
const currentMonth = localMonth()
const month = ref(currentMonth)
const trendMonths = ref(6)
const trendMode = ref('area')
const categoryMode = ref('donut')
const summary = ref(null)
const assetValue = ref(null)
const trend = ref(null)
const categories = ref([])
const budget = ref(null)
const bills = ref([])
const assetLoading = ref(false)
const monthLoading = ref(false)
const trendLoading = ref(false)
const errors = ref({})
const error = computed(() => Object.values(errors.value).some(Boolean))
let latestMonth = 0
let latestTrend = 0

const metrics = [
  { label: '收入', key: 'income', icon: ArrowDown, tone: 'green' },
  { label: '支出', key: 'expense', icon: ArrowUp, tone: 'orange' },
  { label: '结余', key: 'balance', icon: Briefcase, tone: 'accent' },
]
const typeTone = { 1: 'green', 2: 'orange', 3: 'accent' }
const signs = { 1: '+', 2: '−', 3: '' }
const categoryIcons = { 餐饮: Coffee, 购物: ShoppingBag, 交通: Van, 娱乐: Ticket }
const monthLabel = computed(() => Number(month.value.slice(5)) + ' 月')
const categoryColors = computed(() => chartPalette.value.categories)
const trendChart = computed(() => trendOption(trend.value, trendMode.value, chartPalette.value))
const categoryChart = computed(() => categoryOption(categories.value, categoryMode.value, chartPalette.value))
const budgetTone = computed(() => budget.value?.isOverBudget ? 'over' : budget.value?.warned ? 'warn' : 'normal')
const budgetStatus = computed(() => ({ over: '已超支', warn: '接近预算', normal: '使用正常' })[budgetTone.value])

function billIcon(bill) {
  if (bill.type === 3) return Sort
  return categoryIcons[bill.categoryName] || (bill.type === 1 ? Wallet : Ticket)
}

async function loadAsset() {
  assetLoading.value = true
  try {
    const accounts = await getAccounts()
    assetValue.value = accounts.reduce((sum, account) => sum + Number(account.balance), 0)
    errors.value.asset = false
  } catch {
    errors.value.asset = true
  } finally {
    assetLoading.value = false
  }
}

async function loadMonth() {
  const requestId = ++latestMonth
  const selected = month.value
  monthLoading.value = true
  const results = await Promise.allSettled([
    getStatisticsSummary({ month: selected }),
    getBills({ ...monthRange(selected), current: 1, size: 4 }),
    getBudgetProgress({ month: selected }),
  ])
  if (requestId !== latestMonth) return
  const [totals, recent, progress] = results
  summary.value = totals.value
    ? {
        income: Number(totals.value.totalIncome ?? 0),
        expense: Number(totals.value.totalExpense ?? 0),
        balance: Number(totals.value.balance ?? 0),
      }
    : null
  const totalExpense = Number(totals.value?.totalExpense ?? 0)
  categories.value = (totals.value?.categoryStats ?? []).map((item, index) => ({
    categoryId: index,
    categoryName: item.name,
    amount: Number(item.amount ?? 0),
    percent: totalExpense > 0 ? Number(item.amount) / totalExpense : 0,
  }))
  bills.value = recent.value?.records ?? []
  const budgetSummary = progress.value
  budget.value =
    budgetSummary && budgetSummary.totalBudget != null
      ? {
          used: Number(budgetSummary.usedAmount ?? 0),
          amount: Number(budgetSummary.totalBudget),
          progress: Number(budgetSummary.totalPercent ?? 0),
          isOverBudget: budgetSummary.alertLevel === 'OVER',
          warned: budgetSummary.alertLevel === 'WARN',
        }
      : null
  errors.value.month = results.some(({ status }) => status === 'rejected')
  monthLoading.value = false
  loadTrend()
}

async function loadTrend() {
  const requestId = ++latestTrend
  trendLoading.value = true
  try {
    // 后端按年返回 12 个月，前端切片展示所选「近 N 个月」
    const data = await getStatisticsTrend({ year: Number(month.value.slice(0, 4)) })
    const rows = data?.monthlyStats ?? []
    const sliced = rows.slice(-trendMonths.value)
    if (requestId !== latestTrend) return
    trend.value = sliced.length
      ? {
          months: sliced.map((item) => item.month),
          income: sliced.map((item) => Number(item.income ?? 0)),
          expense: sliced.map((item) => Number(item.expense ?? 0)),
        }
      : null
    errors.value.trend = false
  } catch {
    if (requestId === latestTrend) errors.value.trend = true
  } finally {
    if (requestId === latestTrend) trendLoading.value = false
  }
}

function loadAll() {
  loadAsset()
  loadMonth()
}

onMounted(loadAll)
</script>

<style scoped>
.dashboard { --dashboard-gap: 17px; }
.dashboard-error { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.metrics { display: grid; grid-template-columns: 1.5fr repeat(3, minmax(0, 1fr)); gap: var(--dashboard-gap); margin-bottom: var(--dashboard-gap); }
.asset-card { min-width: 0; min-height: 145px; position: relative; isolation: isolate; overflow: hidden; border-radius: 16px; background: var(--asset-gradient); color: var(--asset-ink); border: 1px solid var(--line); display: flex; flex-direction: column; align-items: flex-start; justify-content: center; padding: 17px 21px; }
.asset-label { display: flex; align-items: center; gap: 8px; color: var(--asset-ink); font-size: 13px; }
.asset-label .el-icon { font-size: 17px; }
.asset-amount { margin: 11px 0; font-size: clamp(21px, 2.25vw, 38px); letter-spacing: -.035em; font-variant-numeric: tabular-nums; overflow-wrap: anywhere; line-height: 1.1; }
.asset-amount small { color: var(--asset-ink); font-size: .62em; }
.asset-link { display: inline-flex; align-items: center; gap: 5px; color: var(--asset-ink); font-size: 12px; }
.asset-link:hover { text-decoration: underline; }
.asset-link:focus-visible { outline-color: var(--asset-ink); }
.asset-orbit { position: absolute; z-index: -1; border: 1px solid color-mix(in srgb, var(--asset-ink) 14%, transparent); border-radius: 50%; width: 215px; height: 215px; right: -78px; top: -45px; background: radial-gradient(circle, color-mix(in srgb, var(--asset-ink) 8%, transparent), transparent 70%); }
.asset-orbit i { position: absolute; inset: 14px; border: 1px solid color-mix(in srgb, var(--asset-ink) 12%, transparent); border-radius: 50%; }
.asset-orbit i:nth-child(2) { inset: 33px; }
.asset-orbit i:nth-child(3) { inset: 54px; background: color-mix(in srgb, var(--surface) 14%, transparent); }
.asset-orbit::after { content: ''; position: absolute; width: 8px; height: 8px; top: 133px; left: 19px; background: color-mix(in srgb, var(--asset-ink) 27%, var(--asset-end)); border-radius: 50%; }
.metric { padding: 17px 18px; display: flex; flex-direction: column; align-items: flex-start; justify-content: center; gap: 8px; }
.metric-icon, .bill-icon { height: 35px; width: 35px; border-radius: 10px; display: grid; flex: none; place-items: center; font-size: 18px; }
[data-tone="green"] { color: var(--income); }
[data-tone="orange"] { color: var(--expense); }
[data-tone="accent"] { color: var(--primary); }
.metric-icon[data-tone="green"], .bill-icon[data-tone="green"] { background: var(--income-soft); }
.metric-icon[data-tone="orange"], .bill-icon[data-tone="orange"] { background: var(--expense-soft); }
.metric-icon[data-tone="accent"], .bill-icon[data-tone="accent"] { background: var(--accent-soft); }
.metric-label { color: var(--muted); font-size: 13px; font-weight: 560; }
.metric strong { font-size: clamp(18px, 1.75vw, 28px); letter-spacing: -.035em; font-variant-numeric: tabular-nums; overflow-wrap: anywhere; }
.metric strong small { font-size: .66em; color: var(--muted); }
.dashboard-grid { display: grid; grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr); gap: var(--dashboard-gap); }
.chart-panel, .lower-panel { padding: 18px 20px; }
.panel-heading { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; }
.panel-heading h2 { font-size: 16px; font-weight: 700; margin-bottom: 5px; }
.panel-heading p { color: var(--muted); font-size: 12px; line-height: 1.4; }
.panel-heading .text-link { margin-top: 3px; }
.chart-panel .panel-heading { flex-wrap: wrap; }
.chart-panel .chart-actions { margin-left: auto; }
.budget-progress.warn { --el-color-primary: var(--warning); }
.budget-progress.over { --el-color-primary: var(--expense); }
.chart-key { display: flex; justify-content: flex-end; gap: 15px; color: var(--muted); font-size: 12px; margin: 11px 2px 0; }
.chart-key span { display: flex; align-items: center; gap: 6px; }
.chart-key span::before { content: ''; width: 11px; height: 3px; border-radius: 4px; background: var(--chart-income); }
.chart-key .expense-key::before { background: var(--chart-expense); }
.trend-plot { height: 184px; }
.category-content { min-height: 209px; display: grid; grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr); gap: 14px; align-items: center; }
.donut-plot { position: relative; height: 160px; }
.donut-plot:only-child { grid-column: 1 / -1; }
.category-content.category-ranked { grid-template-columns: minmax(0, 1fr); }
.category-ranked .donut-plot { height: 181px; }
.donut-total { position: absolute; inset: 0; display: grid; align-content: center; justify-items: center; gap: 5px; pointer-events: none; }
.donut-total span { font-size: 11px; color: var(--muted); }
.donut-total strong { font-size: clamp(12px, 1.15vw, 18px); letter-spacing: -.04em; }
.category-key { list-style: none; padding: 0; display: grid; gap: 11px; font-size: 12px; max-height: 194px; overflow-y: auto; scrollbar-width: thin; }
.category-key li { display: grid; grid-template-columns: 8px minmax(0, 1fr) auto; align-items: center; gap: 7px; color: var(--muted); }
.category-key li i { height: 8px; width: 8px; border-radius: 3px; }
.category-key li span { overflow-wrap: anywhere; }
.category-key strong { color: var(--ink); font-variant-numeric: tabular-nums; }
.recent-list { list-style: none; padding: 0; margin-top: 9px; }
.recent-list li { min-height: 57px; display: grid; grid-template-columns: 35px minmax(0, 1fr) auto minmax(85px, auto); gap: 10px; align-items: center; border-bottom: 1px solid var(--line); }
.recent-list li:last-child { border-bottom: 0; }
.bill-title { min-width: 0; display: grid; gap: 4px; }
.bill-title strong, .bill-title span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.bill-title strong { font-size: 13px; }
.bill-title span, .recent-list time { color: var(--muted); font-size: 11px; }
.bill-amount { text-align: right; font-size: 13px; font-variant-numeric: tabular-nums; }
.budget-content { display: grid; gap: 12px; padding: 15px; margin-top: 17px; border: 1px solid var(--line); background: var(--surface-subtle); border-radius: 12px; }
.budget-title, .budget-content p { display: flex; justify-content: space-between; align-items: center; gap: 6px; }
.budget-title { font-size: 13px; }
.budget-title span { padding: 4px 7px; border-radius: 5px; font-size: 11px; }
.budget-title .normal { color: var(--income); background: var(--income-soft); }
.budget-title .warn { color: var(--warning); background: var(--warning-soft); }
.budget-title .over { color: var(--expense); background: var(--expense-soft); }
.budget-amount strong { font-size: 22px; letter-spacing: -.04em; }
.budget-amount span, .budget-content p { font-size: 11px; color: var(--muted); }
.section-empty { min-height: 111px; display: grid; place-content: center; justify-items: center; gap: 9px; color: var(--muted); font-size: 13px; }

@media (max-width: 1150px) { .category-content { gap: 8px; } .dashboard-grid { grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr); } }
@media (max-width: 950px) {
  .metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .dashboard-grid { grid-template-columns: 1fr; }
  .category-content { grid-template-columns: minmax(0, 190px) minmax(0, 260px); justify-content: center; }
}
@media (max-width: 460px) {
  .dashboard { --dashboard-gap: 10px; }
  .chart-panel, .lower-panel, .metric, .asset-card { padding: 12px; }
  .asset-card { min-height: 125px; }
  .metric strong, .asset-amount { font-size: 17px; }
  .category-content { grid-template-columns: 1fr; }
  .category-key { padding-bottom: 9px; }
  .recent-list li { grid-template-columns: 30px minmax(0, 1fr) auto; gap: 6px; }
  .recent-list time { display: none; }
  .bill-icon { width: 30px; height: 30px; }
}
</style>