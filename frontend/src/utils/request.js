import axios from 'axios'
import { ElMessage } from 'element-plus'

const TOKEN_KEY = 'finance_token'
// Real API calls are the default. The in-memory demo backend is opt-in via VITE_API_MODE=mock.
export const demoMode = import.meta.env.DEV && import.meta.env.VITE_API_MODE === 'mock'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
})

service.interceptors.request.use(async (config) => {
  const token = getToken()
  if (token) config.headers.Authorization = 'Bearer ' + token
  if (demoMode) {
    const { mockRequest } = await import('./demo')
    config.adapter = async () => ({
      data: await mockRequest(config, token),
      status: 200,
      statusText: 'OK',
      headers: {},
      config,
    })
  }
  return config
})

function showError(message, status, url) {
  const publicRoute = url === '/auth/login' || url === '/auth/register'
  if (status === 401 && !publicRoute) {
    clearToken()
    localStorage.removeItem('finance_user')
    if (!['/login', '/register'].includes(window.location.pathname)) {
      window.location.replace('/login')
    }
  }
  ElMessage.error(message)
}

service.interceptors.response.use(
  async (response) => {
    let data = response.data
    if (data instanceof Blob) {
      if (!data.type.includes('json')) return data
      data = JSON.parse(await data.text())
    }
    if (data?.code === 200) return data.data
    const message = data?.msg || '请求失败，请稍后重试'
    showError(message, data?.code, response.config.url)
    throw new Error(message)
  },
  async (error) => {
    const response = error.response
    let body = response?.data
    if (body instanceof Blob && body.type.includes('json')) {
      body = await body.text().then(JSON.parse).catch(() => null)
    }
    const message = body?.msg || (response?.status === 401 ? '登录已失效，请重新登录' : '无法连接服务，请稍后重试')
    showError(message, response?.status, error.config?.url)
    throw error
  },
)

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

export default service
