<template>
  <div class="statistics-page">
    <!-- 月份选择 + 收入/支出/结余总览 -->
    <el-card shadow="never">
      <div class="toolbar">
        <el-date-picker
          v-model="month"
          type="month"
          placeholder="选择月份"
          value-format="YYYY-MM"
          @change="loadAll"
        />
        <span class="toolbar-note">仅统计收入与支出，转账不改变资产净值不计入</span>
      </div>
      <div class="summary" v-loading="summaryLoading">
        <div class="summary-card income">
          <span class="label">收入</span>
          <span class="value">¥ {{ formatMoney(summary.income) }}</span>
        </div>
        <div class="summary-card expense">
          <span class="label">支出</span>
          <span class="value">¥ {{ formatMoney(summary.expense) }}</span>
        </div>
        <div class="summary-card balance">
          <span class="label">结余</span>
          <span class="value">¥ {{ formatMoney(summary.balance) }}</span>
        </div>
      </div>
    </el-card>

    <!-- 收支趋势折线图 -->
    <el-card shadow="never" v-loading="trendLoading">
      <template #header>
        <div class="card-header">
          <span>收支趋势</span>
          <el-radio-group v-model="trendMonths" size="small" @change="loadTrend">
            <el-radio-button :label="12">12 个月</el-radio-button>
            <el-radio-button :label="6">6 个月</el-radio-button>
            <el-radio-button :label="3">3 个月</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      <div ref="trendRef" class="chart" />
    </el-card>

    <el-row :gutter="16">
      <!-- 分类占比饼图 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" v-loading="categoryLoading">
          <template #header>
            <div class="card-header">
              <span>分类占比</span>
              <el-radio-group v-model="categoryType" size="small" @change="loadCategory">
                <el-radio-button :label="2">支出</el-radio-button>
                <el-radio-button :label="1">收入</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="pieRef" class="chart chart-half" />
        </el-card>
      </el-col>

      <!-- 分类明细列表 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span>{{ categoryType === 1 ? '收入分类明细' : '支出分类明细' }}</span>
          </template>
          <el-table :data="categoryList" border stripe size="small">
            <el-table-column label="分类" prop="categoryName" min-width="100" />
            <el-table-column label="金额" width="120" align="right">
              <template #default="{ row }">
                ¥ {{ formatMoney(row.amount) }}
              </template>
            </el-table-column>
            <el-table-column label="占比" min-width="150">
              <template #default="{ row }">
                <el-progress :percentage="Math.round(row.percent * 100)" />
              </template>
            </el-table-column>
          </el-table>
          <el-empty
            v-if="!categoryList.length"
            description="本月暂无该类型数据"
            :image-size="60"
          />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'
import {
  getStatisticsSummary,
  getStatisticsTrend,
  getStatisticsCategory,
} from '../api/statistics'

const month = ref(getDefaultMonth())
const summary = reactive({ income: 0, expense: 0, balance: 0 })
const summaryLoading = ref(false)

const trendMonths = ref(6)
const trendLoading = ref(false)
const trendRef = ref()
let trendChart = null

const categoryType = ref(2)
const categoryLoading = ref(false)
const categoryList = ref([])
const pieRef = ref()
let pieChart = null

function getDefaultMonth() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

function formatMoney(n) {
  return Number(n || 0).toFixed(2)
}

function disposeChart(key) {
  if (key === 'trend' && trendChart) {
    trendChart.dispose()
    trendChart = null
  }
  if (key === 'pie' && pieChart) {
    pieChart.dispose()
    pieChart = null
  }
}

async function loadSummary() {
  summaryLoading.value = true
  try {
    const res = await getStatisticsSummary({ month: month.value })
    Object.assign(summary, res)
  } finally {
    summaryLoading.value = false
  }
}

async function loadTrend() {
  trendLoading.value = true
  try {
    const res = await getStatisticsTrend({ months: trendMonths.value })
    disposeChart('trend')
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
          itemStyle: { color: '#67C23A' },
        },
        {
          name: '支出',
          type: 'line',
          smooth: true,
          data: res.expense,
          itemStyle: { color: '#F56C6C' },
        },
      ],
    })
  } finally {
    trendLoading.value = false
  }
}

async function loadCategory() {
  categoryLoading.value = true
  try {
    const res = await getStatisticsCategory({
      month: month.value,
      type: categoryType.value,
    })
    categoryList.value = res
    disposeChart('pie')
    pieChart = echarts.init(pieRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)' },
      legend: { type: 'scroll', orient: 'vertical', right: 0, top: 'center' },
      series: [
        {
          name: categoryType.value === 1 ? '收入' : '支出',
          type: 'pie',
          radius: ['40%', '65%'],
          center: ['38%', '50%'],
          avoidLabelOverlap: true,
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          data: res.map((x) => ({
            name: x.categoryName,
            value: x.amount,
          })),
        },
      ],
    })
  } finally {
    categoryLoading.value = false
  }
}

function loadAll() {
  loadSummary()
  loadCategory()
  loadTrend()
}

function handleResize() {
  trendChart?.resize()
  pieChart?.resize()
}

onMounted(() => {
  loadAll()
  window.addEventListener('resize', handleResize)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  disposeChart('trend')
  disposeChart('pie')
})
</script>

<style scoped>
.statistics-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.toolbar-note {
  font-size: 12px;
  color: #909399;
}

.summary {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.summary-card {
  flex: 1;
  min-width: 180px;
  border-radius: 8px;
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: #fff;
}

.summary-card.income {
  background: linear-gradient(135deg, #67c23a, #54a72e);
}

.summary-card.expense {
  background: linear-gradient(135deg, #f56c6c, #e05555);
}

.summary-card.balance {
  background: linear-gradient(135deg, #409eff, #2f7fe0);
}

.summary-card .label {
  font-size: 13px;
  opacity: 0.85;
}

.summary-card .value {
  font-size: 26px;
  font-weight: 700;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart {
  height: 320px;
}

.chart-half {
  height: 300px;
}

.detail-card :deep(.el-card__body) {
  height: calc(300px + 56px);
  overflow: auto;
}
</style>