import request from '../utils/request'

// 预算列表（month：yyyy-MM，缺省当月）
export function getBudgets(params) {
  return request.get('/budget/list', { params })
}

// 设置预算（幂等：同月同分类重复提交即更新，新增与编辑共用）
export function setBudget(data) {
  return request.post('/budget/set', data)
}

// 当月预算进度（总额 + 各分类已用/进度/预警）
export function getBudgetProgress(params) {
  return request.get('/budget/current', { params })
}