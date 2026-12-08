import { defineStore } from 'pinia'
import { orderApi } from '../api'

export const useOrderStore = defineStore('orders', {
  state: () => ({
    scope: 'buying',
    list: []
  }),
  actions: {
    reset() { this.scope = 'buying'; this.list = [] },
    async load(scope = this.scope) {
      this.scope = scope
      this.list = scope === 'selling' ? await orderApi.selling() : await orderApi.buying()
      return this.list
    },
    async act(orderId, action, payload) {
      switch (action) {
        case 'confirm': return orderApi.confirm(orderId)
        case 'reject': return orderApi.reject(orderId)
        case 'complete': return orderApi.complete(orderId, payload)
        case 'cancel': return orderApi.cancel(orderId)
        default: throw new Error('未知操作')
      }
    }
  }
})
