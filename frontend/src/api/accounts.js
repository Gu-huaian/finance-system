import request from '../utils/request'

// 账户列表
export function getAccounts() {
  return request.get('/accounts')
}

// 账户详情
export function getAccountDetail(id) {
  return request.get(`/accounts/${id}`)
}

// 新增账户（type：1-现金，2-银行卡，3-支付宝，4-微信，5-其他）
export function addAccount(data) {
  return request.post('/accounts', data)
}

// 修改账户
export function updateAccount(id, data) {
  return request.put(`/accounts/${id}`, data)
}

// 删除账户
export function deleteAccount(id) {
  return request.delete(`/accounts/${id}`)
}