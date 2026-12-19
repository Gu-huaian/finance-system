import request from '../utils/request'

// 预算列表（month：yyyy-MM，缺省当月）
export function getBudgets(params) {
  return request.get('/budgets', { params })
}

// 预算详情
export function getBudgetDetail(id) {
  return request.get(`/budgets/${id}`)
}

// 新增预算
export function addBudget(data) {
  return request.post('/budgets', data)
}

// 修改预算
export function updateBudget(id, data) {
  return request.put(`/budgets/${id}`, data)
}

// 删除预算
export function deleteBudget(id) {
  return request.delete(`/budgets/${id}`)
}

// 预算进度
export function getBudgetProgress(params) {
  return request.get('/budgets/progress', { params })
}