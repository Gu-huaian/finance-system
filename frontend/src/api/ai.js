import request from '../utils/request'

// AI 解析自然语言记账
export function parseText(data) {
  return request.post('/ai/parse', data)
}

// AI 记录列表
export function getAiRecords(params) {
  return request.get('/ai/records', { params })
}

// AI 记录详情
export function getAiRecordDetail(id) {
  return request.get(`/ai/records/${id}`)
}

// 确认 AI 解析结果入账
export function confirmAiRecord(id, data) {
  return request.post(`/ai/records/${id}/confirm`, data)
}