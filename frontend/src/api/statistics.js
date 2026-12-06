import request from '../utils/request'

// 收支总览
export function getStatisticsSummary(params) {
  return request.get('/statistics/summary', { params })
}

// 收支趋势（最近 N 个月）
export function getStatisticsTrend(params) {
  return request.get('/statistics/trend', { params })
}

// 分类占比
export function getStatisticsCategory(params) {
  return request.get('/statistics/category', { params })
}