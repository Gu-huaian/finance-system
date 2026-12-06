import request from '../utils/request'

// 月度汇总：总收入/总支出/结余/分类构成/近30日趋势
export function getStatisticsSummary(params) {
  return request.get('/stat/monthly', { params })
}

// 年度趋势：按月收支汇总/分类排行
export function getStatisticsTrend(params) {
  return request.get('/stat/yearly', { params })
}