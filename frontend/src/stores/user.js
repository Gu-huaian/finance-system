import { defineStore } from 'pinia'
import { login as loginApi } from '../api/auth'
import { setToken, clearToken } from '../utils/request'

const USER_KEY = 'finance_user'

export const useUserStore = defineStore('user', {
  state: () => {
    let userInfo = {}
    try {
      userInfo = JSON.parse(localStorage.getItem(USER_KEY) || '{}')
    } catch (e) {
      userInfo = {}
    }
    return {
      userInfo,
    }
  },

  getters: {
    // 顶部展示用昵称或用户名
    nickname: (state) => state.userInfo.nickname || state.userInfo.username || '用户',
    // 头像首字符
    nicknameChar: (state) =>
      (state.userInfo.nickname || state.userInfo.username || '用').charAt(0),
  },

  actions: {
    async login(form) {
      const data = await loginApi(form)
      setToken(data.token)
      this.userInfo = data
      localStorage.setItem(USER_KEY, JSON.stringify(data))
      return data
    },

    logout() {
      clearToken()
      localStorage.removeItem(USER_KEY)
      this.userInfo = {}
    },
  },
})