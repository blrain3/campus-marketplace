import { defineStore } from 'pinia'
import { productApi } from '../api'

export const useCatalogStore = defineStore('catalog', {
  state: () => ({
    products: [],
    categories: [],
    keyword: '',
    current: null
  }),
  actions: {
    async loadCategories() {
      if (this.categories.length) return this.categories
      this.categories = await productApi.categories()
      return this.categories
    },
    async loadProducts(params = { page: 1, size: 30 }) {
      const data = await productApi.page(params)
      this.products = data.records || []
      return this.products
    },
    async search(keyword) {
      this.keyword = keyword
      this.products = await productApi.search(keyword)
      return this.products
    },
    async openDetail(id) {
      this.current = await productApi.detail(id)
      return this.current
    }
  }
})
