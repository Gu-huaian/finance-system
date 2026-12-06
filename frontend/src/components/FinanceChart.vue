<template>
  <div v-if="option" ref="host" class="chart-host" role="img" :aria-label="label"></div>
  <div v-else class="chart-empty">
    <el-icon><DataAnalysis /></el-icon>
    <span>{{ emptyText }}</span>
  </div>
</template>

<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { DataAnalysis } from '@element-plus/icons-vue'
import { init, use } from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([BarChart, LineChart, PieChart, GridComponent, TooltipComponent, CanvasRenderer])

const props = defineProps({
  option: Object,
  label: String,
  emptyText: { type: String, default: '暂无数据' },
})
const host = ref(null)

let chart
let observer
let element

function disposeChart() {
  observer?.disconnect()
  chart?.dispose()
  chart = undefined
  element = undefined
}

watch([host, () => props.option], ([container, option]) => {
  if (container !== element) disposeChart()
  if (!container || !option) return
  if (!chart) {
    element = container
    chart = init(element)
    observer = new ResizeObserver(() => chart?.resize())
    observer.observe(element)
  }
  chart.setOption(option, { notMerge: true })
}, { flush: 'post', immediate: true })

onBeforeUnmount(disposeChart)
</script>

<style scoped>
.chart-host, .chart-empty { width: 100%; height: 100%; min-height: 130px; }
.chart-empty { display: grid; place-content: center; justify-items: center; gap: 10px; color: var(--muted); font-size: 13px; }
.chart-empty .el-icon { display: grid; place-items: center; width: 39px; height: 39px; border-radius: 11px; color: var(--primary); background: var(--accent-soft); font-size: 19px; }
</style>
