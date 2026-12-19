import request from '../utils/request'

// 分类列表（type：1-收入，2-支出，为空返回全部）
export function getCategories(params, presets = false) {
  return request.get(presets ? '/admin/categories' : '/categories', { params })
}

// 分类详情
export function getCategoryDetail(id) {
  return request.get(`/categories/${id}`)
}

// 新增分类
export function addCategory(data, presets = false) {
  return request.post(presets ? '/admin/categories' : '/categories', data)
}

// 修改分类
export function updateCategory(id, data, presets = false) {
  const path = presets ? '/admin/categories' : '/categories'
  return request.put(path + '/' + id, data)
}

// 删除分类
export function deleteCategory(id, presets = false) {
  const path = presets ? '/admin/categories' : '/categories'
  return request.delete(path + '/' + id)
}
