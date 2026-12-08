import { defineStore } from 'pinia'
import { authApi } from '../api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    me: {},
    loading: false
  }),
  getters: {
    loggedIn: (s) => !!s.token,
    isAdmin: (s) => s.me?.role === 'admin'
  },
  actions: {
    async login(payload) {
      const data = await authApi.login(payload)
      this.token = data.token
      localStorage.setItem('token', data.token)
      await this.fetchMe()
      return data
    },
    async register(payload) {
      return authApi.register(payload)
    },
    async fetchMe() {
      if (!this.token) return null
      this.me = await authApi.me()
      return this.me
    },
    logout() {
      this.token = ''
      this.me = {}
      localStorage.removeItem('token')
    }
  }
})
