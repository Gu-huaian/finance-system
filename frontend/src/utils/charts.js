import { computed } from 'vue'
import { theme } from '../stores/appearance'
import { formatMoney } from './finance'

export const trendModes = [
  { value: 'line', label: '折线图' },
  { value: 'area', label: '面积图' },
  { value: 'bar', label: '柱状图' },
]
export const categoryModes = [
  { value: 'donut', label: '环形图' },
  { value: 'pie', label: '饼图' },
  { value: 'bar', label: '条形图' },
]
export const categoryRankLimit = 7

export const chartPalette = computed(() => {
  const dark = theme.value === 'night' || theme.value === 'black'
  const style = getComputedStyle(document.documentElement)
  const read = (name) => style.getPropertyValue('--' + name).trim()
  return {
    dark,
    surface: read('surface'),
    ink: read('ink'),
    muted: read('muted'),
    line: read('line'),
    axis: read('control-line'),
    income: read('chart-income'),
    expense: read('chart-expense'),
    categories: Array.from({ length: 7 }, (_, index) => read('chart-category-' + (index + 1))),
  }
})

const currency = (value) => '¥ ' + formatMoney(value)
const compactLabel = new Intl.NumberFormat('zh-CN', { notation: 'compact', maximumFractionDigits: 1 })

function tooltip(palette, trigger) {
  return {
    trigger,
    confine: true,
    backgroundColor: palette.surface,
    borderColor: palette.axis,
    textStyle: { color: palette.ink },
    valueFormatter: currency,
  }
}

function areaFill(color) {
  return {
    color: {
      type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
      colorStops: [
        { offset: 0, color: color + '46' },
        { offset: 1, color: color + '05' },
      ],
    },
  }
}

export function trendOption(data, mode, palette) {
  if (!data?.months?.length || ![...data.income, ...data.expense].some(Number)) return null
  const dates = data.months.map((month) => Number(month.slice(-2)) + '月')
  const columns = mode === 'bar'
  const colors = [palette.income, palette.expense]
  return {
    darkMode: palette.dark,
    color: colors,
    tooltip: tooltip(palette, 'axis'),
    grid: { top: 15, right: 19, bottom: 29, left: 53 },
    xAxis: {
      type: 'category',
      data: dates,
      boundaryGap: columns,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: palette.axis } },
      axisLabel: { color: palette.muted, margin: 10, hideOverlap: true },
    },
    yAxis: {
      type: 'value',
      splitNumber: 4,
      axisLabel: { color: palette.muted, formatter: (value) => compactLabel.format(value) },
      splitLine: { lineStyle: { color: palette.line, type: 'dashed' } },
    },
    series: ['收入', '支出'].map((name, index) => {
      const common = { name, data: index === 0 ? data.income : data.expense }
      if (columns) {
        return {
          ...common,
          type: 'bar',
          barMaxWidth: 27,
          itemStyle: { borderRadius: [4, 4, 0, 0] },
        }
      }
      return {
        ...common,
        type: 'line',
        smooth: mode === 'area' ? .32 : false,
        showSymbol: dates.length <= 6,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { width: 2.5, type: index === 0 ? 'solid' : 'dashed' },
        areaStyle: mode === 'area' ? areaFill(colors[index]) : undefined,
      }
    }),
  }
}

export function categoryOption(data, mode, palette) {
  if (!data?.length) return null
  const points = data.map(({ categoryName, amount, percent }, index) => ({
    name: categoryName,
    value: Number(amount),
    percent,
    itemStyle: { color: palette.categories[index % palette.categories.length] },
  }))
  const options = {
    darkMode: palette.dark,
    color: palette.categories,
    tooltip: tooltip(palette, 'item'),
  }
  if (mode === 'bar') {
    const ranked = points.slice(0, categoryRankLimit)
    return {
      ...options,
      grid: { top: 8, right: 37, bottom: 12, left: 60 },
      xAxis: { type: 'value', show: false, max: Math.max(...ranked.map((item) => item.value)) * 1.12 },
      yAxis: {
        type: 'category', inverse: true, data: ranked.map((item) => item.name),
        axisTick: { show: false }, axisLine: { show: false },
        axisLabel: { color: palette.muted, width: 53, overflow: 'truncate' },
      },
      series: [{
        type: 'bar', barMaxWidth: 18, data: ranked,
        itemStyle: { borderRadius: [0, 4, 4, 0] },
        label: { show: true, position: 'right', color: palette.ink, fontSize: 11, formatter: ({ data }) => Math.round(data.percent * 100) + '%' },
      }],
    }
  }
  return {
    ...options,
    series: [{
      type: 'pie',
      radius: [mode === 'pie' ? '0%' : '69%', '91%'],
      label: { show: false },
      itemStyle: { borderRadius: 5, borderColor: palette.surface, borderWidth: 2 },
      data: points,
    }],
  }
}
