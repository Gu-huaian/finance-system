import request from '../utils/request'

// AI 月度消费分析 { month: 'yyyy-MM' }
export function analyzeMonth(data) {
  return request.post('/ai/analyze', data)
}

// AI 文本分类识别 { text }
export function classifyText(data) {
  return request.post('/ai/classify', data)
}

// AI 月度总结 { month: 'yyyy-MM' }
export function summaryMonth(data) {
  return request.post('/ai/summary', data)
}

// AI 分类历史记录（分页）{ pageNum, pageSize }
export function getClassifyLogs(params) {
  return request.get('/ai/classify/page', { params })
}