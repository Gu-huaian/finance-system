import request from '../utils/request'

// 账单分页查询
export function getBills(params) {
  return request.get('/bills', { params })
}

// 账单详情
export function getBillDetail(id) {
  return request.get(`/bills/${id}`)
}

// 新增账单（记账）
export function addBill(data) {
  return request.post('/bills', data)
}

// 修改账单
export function updateBill(id, data) {
  return request.put(`/bills/${id}`, data)
}

// 删除账单
export function deleteBill(id) {
  return request.delete(`/bills/${id}`)
}

// 导出账单（CSV）
export function exportBills(params) {
  return request.get('/bills/export', { params, responseType: 'blob' })
}