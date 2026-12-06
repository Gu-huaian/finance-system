<template>
  <div>
    <PageHeading title="统计分析" description="对比月度收支变化，查看各分类的金额与占比。">
      <template #actions>
        <el-date-picker v-model="month" type="month" format="YYYY 年 M 月" value-format="YYYY-MM" :clearable="false" aria-label="统计月份" style="width: 153px" @change="loadMonth" />
      </template>
    </PageHeading>

    <div class="stat-totals" v-loading="monthLoading">
      <article v-for="metric in metrics" :key="metric.key" class="panel">
        <span>{{ metric.label }}</span>
        <strong :class="metric.key">{{ summary ? '¥ ' + formatMoney(summary[metric.key]) : '—' }}</strong>
      </article>
    </div>

    <div class="stat-grid">
      <el-card shadow="never" v-loading="trendLoading">
        <template #header>
          <div class="stat-heading">
            <h2>收支趋势</h2>
            <div class="chart-actions">
              <ChartModePicker v-model="trendMode" label="收支趋势图表样式" :choices="trendModes" />
              <el-select v-model="trendMonths" size="small" aria-label="趋势月份数" style="width: 104px" @change="loadTrend">
                <el-option v-for="count in [3, 6, 12]" :key="count" :value="count" :label="'近 ' + count + ' 个月'" />
              </el-select>
            </div>
          </div>
        </template>
        <div class="series-key"><span>收入</span><span>支出</span></div>
        <div class="stat-trend">
          <FinanceChart :option="trendChart" label="月度收入与支出趋势" empty-text="所选范围内暂无收支记录" />
        </div>
      </el-card>

      <el-card shadow="never" v-loading="categoryLoading">
        <template #header>
          <div class="stat-heading">
            <h2>分类占比</h2>
            <div class="chart-actions">
              <ChartModePicker v-model="categoryMode" label="分类占比图表样式" :choices="categoryModes" />
              <el-radio-group v-model="categoryType" size="small" @change="loadCategories">
                <el-radio-button :value="2">支出</el-radio-button>
                <el-radio-button :value="1">收入</el-radio-button>
              </el-radio-group>
            </div>
          </div>
        </template>
        <div class="stat-donut">
          <FinanceChart :option="categoryChart" label="分类占比" empty-text="本月暂无所选类型的账单" />
          <div v-if="categoryChart && categoryMode === 'donut'" class="chart-total">
            <span>{{ categoryType === 1 ? '总收入' : '总支出' }}</span>
            <strong>¥ {{ formatMoney(categoryTotal) }}</strong>
          </div>
        </div>
        <p v-if="categoryMode === 'bar' && categories.length > categoryRankLimit" class="rank-note">
          显示金额最高的 {{ categoryRankLimit }} 个分类，完整数据见下方明细
        </p>
      </el-card>
    </div>

    <el-card class="stat-details" shadow="never" v-loading="categoryLoading">
      <template #header><h2>{{ categoryType === 1 ? '收入分类明细' : '支出分类明细' }}</h2></template>
      <el-table :data="categories" empty-text="本月暂无分类数据">
        <el-table-column label="分类" min-width="120">
          <template #default="{ row, $index }"><span class="category-name"><i :style="{ background: categoryColors[$index % categoryColors.length] }"></i>{{ row.categoryName }}</span></template>
        </el-table-column>
        <el-table-column label="金额" min-width="120" align="right">
          <template #default="{ row }">¥ {{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="占比" min-width="150">
          <template #default="{ row, $index }">
            <el-progress :percentage="Math.round(row.percent * 100)" :color="categoryColors[$index % categoryColors.length]" />
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import FinanceChart from '../components/FinanceChart.vue'
import ChartModePicker from '../components/ChartModePicker.vue'
import PageHeading from '../components/PageHeading.vue'
import { getStatisticsSummary, getStatisticsTrend } from '../api/statistics'
import { categoryModes, categoryOption, categoryRankLimit, chartPalette, trendModes, trendOption } from '../utils/charts'
import { formatMoney, localMonth } from '../utils/finance'

const metrics = [
  { label: '月度收入', key: 'income' },
  { label: '月度支出', key: 'expense' },
  { label: '月度结余', key: 'balance' },
]
const selected = useRoute().query.month
const month = ref(typeof selected === 'string' && /^\d{4}-(0[1-9]|1[0-2])$/.test(selected) ? selected : localMonth())
const summary = ref(null)
const trendMonths = ref(6)
const trendMode = ref('line')
const categoryMode = ref('donut')
const trend = ref(null)
const categoryType = ref(2)
const categories = ref([])
const monthLoading = ref(false)
const trendLoading = ref(false)
const categoryLoading = ref(false)
const categoryTotal = computed(() => categories.value.reduce((total, item) => total + Number(item.amount), 0))
const categoryColors = computed(() => chartPalette.value.categories)
const trendChart = computed(() => trendOption(trend.value, trendMode.value, chartPalette.value))
const categoryChart = computed(() => categoryOption(categories.value, categoryMode.value, chartPalette.value))
let latestSummary = 0
let latestCategory = 0
let latestTrend = 0

async function loadSummary() {
  const id = ++latestSummary
  monthLoading.value = true
  try {
    const result = await getStatisticsSummary({ month: month.value })
    if (id === latestSummary) summary.value = mapSummary(result)
  } catch {
    if (id === latestSummary) summary.value = null
  } finally {
    if (id === latestSummary) monthLoading.value = false
  }
}

async function loadTrend() {
  const id = ++latestTrend
  trendLoading.value = true
  try {
    // 后端按年返回 12 个月（含补齐的零值月份），前端切片展示所选「近 N 个月」
    const result = await getStatisticsTrend({ year: Number(month.value.slice(0, 4)) })
    const rows = result?.monthlyStats ?? []
    const sliced = rows.slice(-trendMonths.value)
    if (id === latestTrend) {
      trend.value = sliced.length
        ? {
            months: sliced.map((item) => item.month),
            income: sliced.map((item) => Number(item.income ?? 0)),
            expense: sliced.map((item) => Number(item.expense ?? 0)),
          }
        : null
    }
  } catch {
    if (id === latestTrend) trend.value = null
  } finally {
    if (id === latestTrend) trendLoading.value = false
  }
}

async function loadCategories() {
  const id = ++latestCategory
  categoryLoading.value = true
  try {
    // 后端分类占比来自月度统计 categoryStats（仅支出），收入分类暂无独立统计
    const monthly = await getStatisticsSummary({ month: month.value })
    if (id === latestCategory) categories.value = mapCategoryStats(monthly, categoryType.value)
  } catch {
    if (id === latestCategory) categories.value = []
  } finally {
    if (id === latestCategory) categoryLoading.value = false
  }
}

function mapSummary(vo) {
  if (!vo) return null
  return {
    income: Number(vo.totalIncome ?? 0),
    expense: Number(vo.totalExpense ?? 0),
    balance: Number(vo.balance ?? 0),
  }
}

function mapCategoryStats(vo, type) {
  const stats = type === 2 ? vo?.categoryStats ?? [] : []
  const total = Number(vo?.totalExpense ?? 0)
  return stats.map((item, index) => ({
    categoryId: index,
    categoryName: item.name,
    amount: Number(item.amount ?? 0),
    percent: total > 0 ? Number(item.amount) / total : 0,
  }))
}

function loadMonth() {
  loadSummary()
  loadCategories()
  loadTrend()
}

onMounted(loadMonth)
</script>

<style scoped>
.stat-totals, .stat-grid { display: grid; gap: 17px; margin-bottom: 17px; }
.stat-totals { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.stat-totals article { display: grid; gap: 9px; padding: 17px 20px; }
.stat-totals span, .chart-total span { font-size: 13px; color: var(--muted); }
.stat-totals strong { font-size: clamp(16px, 2.4vw, 29px); letter-spacing: -.03em; overflow-wrap: anywhere; }
.income { color: var(--income); }
.expense { color: var(--expense); }
.balance { color: var(--primary); }
.stat-grid { grid-template-columns: minmax(0, 1.55fr) minmax(0, 1fr); }
.stat-heading { display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; }
h2 { font-size: 16px; }
.stat-trend, .stat-donut { height: 205px; }
.stat-donut { position: relative; margin-top: 15px; }
.series-key { display: flex; justify-content: flex-end; gap: 15px; color: var(--muted); font-size: 12px; }
.series-key span { display: inline-flex; align-items: center; gap: 6px; }
.series-key span::before, .category-name i { content: ''; width: 8px; height: 8px; border-radius: 3px; background: var(--chart-income); }
.series-key span + span::before { background: var(--chart-expense); }
.chart-total { position: absolute; inset: 0; display: grid; align-content: center; justify-items: center; gap: 5px; pointer-events: none; }
.chart-total strong { font-size: 20px; letter-spacing: -.03em; }
.category-name { display: inline-flex; align-items: center; gap: 8px; }
@media (max-width: 950px) { .stat-grid { grid-template-columns: 1fr; } }
@media (max-width: 520px) { .stat-totals { grid-template-columns: 1fr; gap: 8px; } .stat-totals article { padding: 12px; } }
</style>