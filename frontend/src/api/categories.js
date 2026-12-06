import request from '../utils/request'

// 分类列表（type：1-收入，2-支出，为空返回全部）
// 后端查询时自动合并 userId=0 的系统预设分类，无需独立 admin 分支。
export function getCategories(params) {
  return request.get('/categories', { params })
}

// 分类详情
export function getCategoryDetail(id) {
  return request.get(`/categories/${id}`)
}

// 新增分类
export function addCategory(data) {
  return request.post('/categories', data)
}

// 修改分类
export function updateCategory(id, data) {
  return request.put('/categories/' + id, data)
}

// 删除分类
export function deleteCategory(id) {
  return request.delete('/categories/' + id)
}