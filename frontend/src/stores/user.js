import { defineStore } from 'pinia'
import { login as loginApi } from '../api/auth'
import { setToken, clearToken } from '../utils/request'

const USER_KEY = 'finance_user'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY)) || {}
  } catch {
    return {}
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({ userInfo: readUser() }),
  getters: {
    nickname: (state) => state.userInfo.nickname || state.userInfo.username || '用户',
    nicknameChar() { return Array.from(this.nickname)[0] },
    isAdmin: (state) => String(state.userInfo.role).toLowerCase() === 'admin',
  },
  actions: {
    setUserInfo(info) {
      this.userInfo = info
      localStorage.setItem(USER_KEY, JSON.stringify(info))
    },
    async login(form) {
      const { token, ...info } = await loginApi(form)
      setToken(token)
      this.setUserInfo(info)
      return info
    },
    logout() {
      clearToken()
      localStorage.removeItem(USER_KEY)
      this.userInfo = {}
    },
  },
})
